using Presentation.Models;

namespace Presentation.Services;

// Receives live chat events for one signed-in user (one per browser tab).
public interface IChatListener
{
    Task OnMessageAsync(MessageSentEvent message);

    // Live events may have been missed: reload state from the backend.
    Task OnResyncAsync();
}
