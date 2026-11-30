using System.Security.Claims;
using Microsoft.AspNetCore.Components.Authorization;
using Presentation.Models;

namespace Presentation.Services;

// The signed-in tenant's saved listings over application REST API
// The user id comes from the server-side login
public class SavedListingService(HttpClient http, AuthenticationStateProvider authentication)
{
    public async Task<List<int>> GetSavedIdsAsync()
    {
        var user = await GetTenantAsync();
        if (user is null) return [];
        return (await GetSavedListingsAsync()).Select(l => l.Id).ToList();
    }

    public async Task<List<Listing>> GetSavedListingsAsync()
    {
        using var request = await CreateRequestAsync(HttpMethod.Get, "api/saved-listings");
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<Listing>>() ?? [];
    }

    public async Task SetSavedAsync(int listingId, bool saved)
    {
        using var request = await CreateRequestAsync(saved ? HttpMethod.Put : HttpMethod.Delete, $"api/saved-listings/{listingId}");
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
    }

    private async Task<HttpRequestMessage> CreateRequestAsync(HttpMethod method, string url)
    {
        var user = await GetTenantAsync() ?? throw new HttpRequestException("Only signed-in tenants can save listings.");
        var request = new HttpRequestMessage(method, url);
        request.Headers.Add("X-User-Id", user.FindFirstValue(ClaimTypes.NameIdentifier));
        return request;
    }

    private async Task<ClaimsPrincipal?> GetTenantAsync()
    {
        var user = (await authentication.GetAuthenticationStateAsync()).User;
        return user.IsInRole("TENANT") ? user : null;
    }
}
