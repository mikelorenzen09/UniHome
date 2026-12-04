using Presentation.Models;

namespace Presentation.Services;

public class LeaseService(HttpClient http, ICurrentUser currentUser)
{
    public async Task<List<RentOption>> GetRentOptionsAsync(int listingId)
    {
        using var response = await http.GetAsync($"api/listings/{listingId}/rent-options");
        if (!response.IsSuccessStatusCode) return [];
        return await response.Content.ReadFromJsonAsync<List<RentOption>>() ?? [];
    }

    public async Task<Lease> RentAsync(int listingId, RentRequest rent)
    {
        var userId = await currentUser.GetIdAsync() ?? throw new HttpRequestException("Sign in as a tenant to rent.");
        using var request = new HttpRequestMessage(HttpMethod.Post, $"api/listings/{listingId}/leases");
        request.Headers.Add("X-User-Id", userId.ToString());
        request.Content = JsonContent.Create(rent);
        using var response = await http.SendAsync(request);

        if (response.IsSuccessStatusCode)
            return await response.Content.ReadFromJsonAsync<Lease>()
                   ?? throw new HttpRequestException("The rent could not be confirmed.");

        var error = await ReadErrorAsync(response);
        throw new HttpRequestException(error?.Message ?? "The rent could not be completed. Try again.");
    }

    private static async Task<ErrorResponse?> ReadErrorAsync(HttpResponseMessage response)
    {
        try
        {
            return await response.Content.ReadFromJsonAsync<ErrorResponse>();
        }
        catch (Exception)
        {
            return null;
        }
    }

    private record ErrorResponse(string Message);
}
