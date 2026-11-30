using Presentation.Models;

namespace Presentation.Services;

// Used by the messaging side (e.g. the RabbitMQ consumer): hand live events to the subscribed listeners.
public interface IChatEventSink
{
    // Delivers the event to the listeners of its sender and recipient on this server.
    Task DeliverAsync(MessageSentEvent message);

    // Asks every listener to reload, e.g. after reconnecting to the message broker.
    Task ResyncAllAsync();
}
