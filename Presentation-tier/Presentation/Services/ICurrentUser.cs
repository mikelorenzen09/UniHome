namespace Presentation.Services;

// Who is signed in, as the account id used by the backend.
public interface ICurrentUser
{
    /// <returns>The account id, or null when nobody is signed in.</returns>
    Task<int?> GetIdAsync();
}
