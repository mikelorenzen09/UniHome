using System.Collections.Concurrent;
using Presentation.Models;

namespace Presentation.Services;

// In-memory registry of the chat listeners on this Blazor server (one per open browser tab).
public sealed class ChatNotifier(ILogger<ChatNotifier> log) : IChatEvents, IChatEventSink
{
    private readonly ConcurrentDictionary<int, ConcurrentDictionary<Guid, IChatListener>> listeners = new();

    public IDisposable Subscribe(int userId, IChatListener listener)
    {
        var id = Guid.NewGuid();
        listeners.GetOrAdd(userId, _ => new()).TryAdd(id, listener);
        return new Subscription(() =>
        {
            if (listeners.TryGetValue(userId, out var forUser)) forUser.TryRemove(id, out _);
        });
    }

    public async Task DeliverAsync(MessageSentEvent message)
    {
        foreach (var userId in new[] { message.RecipientId, message.SenderId }.Distinct())
        {
            if (!listeners.TryGetValue(userId, out var forUser)) continue;
            foreach (var listener in forUser.Values)
                await SafeAsync(() => listener.OnMessageAsync(message));
        }
    }

    public async Task DeliverAsync(NotificationsCreatedEvent notifications)
    {
        foreach (var tenantId in notifications.TenantIds.Distinct())
        {
            if (!listeners.TryGetValue(tenantId, out var forUser)) continue;
            foreach (var listener in forUser.Values)
                await SafeAsync(listener.OnNotificationAsync);
        }
    }

    public async Task ResyncAllAsync()
    {
        foreach (var listener in listeners.Values.SelectMany(forUser => forUser.Values))
            await SafeAsync(listener.OnResyncAsync);
    }

    private async Task SafeAsync(Func<Task> action)
    {
        try { await action(); }
        catch (Exception ex) { log.LogWarning(ex, "Chat listener failed"); }
    }

    private sealed class Subscription(Action dispose) : IDisposable
    {
        public void Dispose() => dispose();
    }
}
