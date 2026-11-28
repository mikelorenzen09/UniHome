using System.Collections.Concurrent;
using Presentation.Models;

namespace Presentation.Services;

// One instance per Blazor server. Each open ChatWidget (one per browser tab) registers here.
public sealed class ChatNotifier(ILogger<ChatNotifier> log)
{
    private sealed record Listener(Func<MessageSentEvent, Task> OnMessage, Func<Task> OnResync);

    private readonly ConcurrentDictionary<int, ConcurrentDictionary<Guid, Listener>> listeners = new();

    public IDisposable Subscribe(int userId, Func<MessageSentEvent, Task> onMessage, Func<Task> onResync)
    {
        var id = Guid.NewGuid();
        listeners.GetOrAdd(userId, _ => new()).TryAdd(id, new Listener(onMessage, onResync));
        return new Subscription(() =>
        {
            if (listeners.TryGetValue(userId, out var forUser)) forUser.TryRemove(id, out _);
        });
    }

    // Called by ChatEventSubscriber for each RabbitMQ delivery.
    public async Task PublishAsync(MessageSentEvent e)
    {
        foreach (var userId in new[] { e.RecipientId, e.SenderId }.Distinct())
        {
            if (!listeners.TryGetValue(userId, out var forUser)) continue;
            foreach (var listener in forUser.Values)
                await SafeAsync(() => listener.OnMessage(e));
        }
    }

    // Called after (re)connecting to RabbitMQ: events may have been missed, so reload from the database.
    public async Task ResyncAllAsync()
    {
        foreach (var listener in listeners.Values.SelectMany(forUser => forUser.Values))
            await SafeAsync(listener.OnResync);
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
