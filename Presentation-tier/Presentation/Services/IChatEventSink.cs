using Presentation.Models;

namespace Presentation.Services;

// Used by the messaging side (e.g. the RabbitMQ consumer): hand live events to the subscribed listeners.
public interface IChatEventSink
{
    // Delivers the event to the listeners of its sender and recipient on this server.
    Task DeliverAsync(MessageSentEvent message);

    // Tells the listeners of each notified tenant on this server to reload their notifications.
    Task DeliverAsync(NotificationsCreatedEvent notifications);

    // Asks every listener to reload, e.g. after reconnecting to the message broker.
    Task ResyncAllAsync();
}
