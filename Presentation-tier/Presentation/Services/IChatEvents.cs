namespace Presentation.Services;

// Used by the UI side: register to receive live chat events for a user.
public interface IChatEvents
{
    /// <returns>Dispose to stop receiving events.</returns>
    IDisposable Subscribe(int userId, IChatListener listener);
}
