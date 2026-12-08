using Presentation.Models;

namespace Presentation.Services;

// The chat state of one browser tab: unread badge, contact list, system notifications and the open conversation.
// All changes run one at a time (UI actions, live events and the periodic resync), so the state stays consistent.
public sealed class ChatSession(IChatApi api, IChatEvents events, ICurrentUser currentUser) : IChatListener, IAsyncDisposable
{
    private static readonly TimeSpan ResyncInterval = TimeSpan.FromSeconds(60);

    private readonly SemaphoreSlim gate = new(1, 1);
    private readonly HashSet<int> seenEvents = [];
    private readonly CancellationTokenSource stop = new();
    private IDisposable? subscription;
    private bool started;

    public int UserId { get; private set; }
    public int Unread { get; private set; }
    public bool IsOpen { get; private set; }
    public bool IsLoadingThread { get; private set; }
    public bool IsSending { get; private set; }
    public string? Error { get; private set; }
    public IReadOnlyList<ChatContact> Contacts { get; private set; } = [];
    public ChatContact? Active { get; private set; }
    public IReadOnlyList<ChatMessage> Thread { get; private set; } = [];
    public int NotificationUnread { get; private set; }
    public IReadOnlyList<Notification> Notifications { get; private set; } = [];
    public bool IsSystemOpen { get; private set; }

    // The badge counts unread messages and unread system notifications.
    public int TotalUnread => Unread + NotificationUnread;

    // Raised after the state changed; the view re-renders.
    public event Func<Task>? Changed;

    /// <returns>False when nobody is signed in.</returns>
    public async Task<bool> StartAsync()
    {
        if (started) return UserId != 0;
        started = true;

        var id = await currentUser.GetIdAsync();
        if (id is null) return false;
        UserId = id.Value;
        subscription = events.Subscribe(UserId, this);
        await RunAsync(LoadUnreadAsync);
        _ = ResyncPeriodicallyAsync(stop.Token);
        return true;
    }

    public Task ToggleAsync() => RunAsync(async () =>
    {
        IsOpen = !IsOpen;
        CloseThread();
        Error = null;
        if (IsOpen) await LoadContactsAsync();
    });

    public Task OpenAsync(ChatContact contact) => RunAsync(async () =>
    {
        Active = contact;
        Thread = [];
        Error = null;
        IsLoadingThread = true;
        await NotifyChangedAsync();
        try
        {
            Thread = await api.GetMessagesAsync(contact.LeaseId);
            IsLoadingThread = false;
            if (contact.UnreadCount > 0) await api.MarkReadAsync(contact.LeaseId);
            Unread = await api.GetUnreadCountAsync();
        }
        catch (ChatApiException)
        {
            Error = "Could not load the conversation.";
        }
        finally
        {
            IsLoadingThread = false;
        }
    });

    public Task OpenSystemAsync() => RunAsync(async () =>
    {
        CloseThread();
        IsSystemOpen = true;
        Error = null;
        await LoadNotificationsAsync();
        await MarkNotificationsReadAsync();
    });

    public Task BackAsync() => RunAsync(async () =>
    {
        CloseThread();
        await LoadContactsAsync();
    });

    /// <returns>True when the message was stored.</returns>
    public async Task<bool> SendAsync(string text)
    {
        var content = text.Trim();
        if (content.Length == 0) return false;

        var sent = false;
        await RunAsync(async () =>
        {
            if (Active is null) return;
            IsSending = true;
            await NotifyChangedAsync();
            try
            {
                AddToThread(await api.SendAsync(Active.LeaseId, content));
                Error = null;
                sent = true;
            }
            catch (ChatApiException)
            {
                Error = "Message not sent. Please try again.";
            }
            finally
            {
                IsSending = false;
            }
        });
        return sent;
    }

    Task IChatListener.OnMessageAsync(MessageSentEvent e) => RunAsync(async () =>
    {
        if (!seenEvents.Add(e.MessageId)) return; // duplicate delivery

        if (Active?.LeaseId == e.LeaseId)
        {
            AddToThread(new ChatMessage(e.MessageId, e.LeaseId, e.SenderId, e.RecipientId, e.Content, e.SentAt, false));
            if (e.RecipientId == UserId)
            {
                try { await api.MarkReadAsync(e.LeaseId); }
                catch (ChatApiException) { /* stays unread; the badge will show it after the next resync */ }
            }
        }
        else if (e.RecipientId == UserId)
        {
            Unread++;
            var contacts = Contacts.ToList();
            var i = contacts.FindIndex(c => c.LeaseId == e.LeaseId);
            if (i >= 0)
            {
                contacts[i] = contacts[i] with
                {
                    UnreadCount = contacts[i].UnreadCount + 1, LastMessage = e.Content, LastMessageAt = e.SentAt
                };
                Contacts = contacts;
            }
            else if (IsOpen && Active is null)
            {
                await LoadContactsAsync(); // a conversation that was not loaded yet
            }
        }
    });

    // New system notifications for this user: reload them, and mark them read if they are on screen.
    Task IChatListener.OnNotificationAsync() => RunAsync(async () =>
    {
        await LoadNotificationsAsync();
        if (IsSystemOpen) await MarkNotificationsReadAsync();
    });

    // The backend is the source of truth: reload the badge, and the list that is visible.
    Task IChatListener.OnResyncAsync() => RunAsync(async () =>
    {
        await LoadUnreadAsync();
        if (IsSystemOpen)
        {
            await LoadNotificationsAsync();
            await MarkNotificationsReadAsync();
        }
        else if (IsOpen && Active is null) await LoadContactsAsync();
    });

    public ValueTask DisposeAsync()
    {
        subscription?.Dispose();
        stop.Cancel();
        Changed = null;
        return ValueTask.CompletedTask;
    }

    private async Task RunAsync(Func<Task> change)
    {
        await gate.WaitAsync();
        try { await change(); }
        finally { gate.Release(); }
        await NotifyChangedAsync();
    }

    private async Task NotifyChangedAsync()
    {
        if (Changed is { } changed) await changed();
    }

    private async Task LoadUnreadAsync()
    {
        try { Unread = await api.GetUnreadCountAsync(); }
        catch (ChatApiException) { /* keep the last known value; the next resync retries */ }
        try { NotificationUnread = await api.GetNotificationUnreadCountAsync(); }
        catch (ChatApiException) { /* same */ }
    }

    private async Task LoadNotificationsAsync()
    {
        try
        {
            Notifications = await api.GetNotificationsAsync();
            NotificationUnread = Notifications.Count(n => !n.Read);
        }
        catch (ChatApiException) { /* keep the last known list; the next resync retries */ }
    }

    // The list keeps its Read flags, so what was new stays marked until the panel is reopened.
    private async Task MarkNotificationsReadAsync()
    {
        if (NotificationUnread == 0) return;
        try
        {
            await api.MarkNotificationsReadAsync();
            NotificationUnread = 0;
        }
        catch (ChatApiException) { /* stays unread; the badge shows it after the next resync */ }
    }

    private async Task LoadContactsAsync()
    {
        try
        {
            Contacts = await api.GetContactsAsync();
            Error = null;
        }
        catch (ChatApiException)
        {
            Error = "Chat is unavailable right now.";
        }
        await LoadNotificationsAsync();
    }

    private void CloseThread()
    {
        Active = null;
        Thread = [];
        IsLoadingThread = false;
        IsSystemOpen = false;
    }

    // Lists are replaced rather than changed, so a render never sees a half-updated list.
    private void AddToThread(ChatMessage message)
    {
        if (Thread.All(m => m.Id != message.Id)) Thread = [.. Thread, message];
    }

    private async Task ResyncPeriodicallyAsync(CancellationToken token)
    {
        using var timer = new PeriodicTimer(ResyncInterval);
        try
        {
            while (await timer.WaitForNextTickAsync(token)) await ((IChatListener)this).OnResyncAsync();
        }
        catch (OperationCanceledException)
        {
        }
    }
}
