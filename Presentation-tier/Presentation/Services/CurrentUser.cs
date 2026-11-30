using System.Security.Claims;
using Microsoft.AspNetCore.Components.Authorization;

namespace Presentation.Services;

// Reads the account id from the login cookie's claims.
public sealed class CurrentUser(AuthenticationStateProvider authentication) : ICurrentUser
{
    public async Task<int?> GetIdAsync()
    {
        var state = await authentication.GetAuthenticationStateAsync();
        return int.TryParse(state.User.FindFirstValue(ClaimTypes.NameIdentifier), out var id) ? id : null;
    }
}
