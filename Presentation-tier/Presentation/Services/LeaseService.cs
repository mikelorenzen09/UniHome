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

    public async Task<List<Lease>> GetMyLeasesAsync()
    {
        using var request = await TenantRequestAsync(HttpMethod.Get, "api/my-leases");
        using var response = await http.SendAsync(request);
        if (!response.IsSuccessStatusCode)
            throw new HttpRequestException((await ReadErrorAsync(response))?.Message ?? "Your leases could not be loaded.");
        return await response.Content.ReadFromJsonAsync<List<Lease>>() ?? [];
    }

    // who rents what in the signed-in landlord's listings
    public async Task<List<RentedApartment>> GetRentedApartmentsAsync()
    {
        var userId = await currentUser.GetIdAsync() ?? throw new HttpRequestException("Sign in as a landlord.");
        using var request = new HttpRequestMessage(HttpMethod.Get, "api/my-listings/rented-apartments");
        request.Headers.Add("X-User-Id", userId.ToString());
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<RentedApartment>>() ?? [];
    }

    public async Task<LeasePayments> GetPaymentsAsync(int leaseId)
    {
        using var request = await TenantRequestAsync(HttpMethod.Get, $"api/my-leases/{leaseId}/payments");
        using var response = await http.SendAsync(request);
        if (response.IsSuccessStatusCode)
            return await response.Content.ReadFromJsonAsync<LeasePayments>()
                   ?? throw new HttpRequestException("The payments could not be loaded.");

        var error = await ReadErrorAsync(response);
        throw new HttpRequestException(error?.Message ?? "The payments could not be loaded.");
    }

    public async Task<Payment> PayNextMonthAsync(int leaseId)
    {
        using var request = await TenantRequestAsync(HttpMethod.Post, $"api/my-leases/{leaseId}/payments");
        request.Content = JsonContent.Create(new PayRequest(true));
        using var response = await http.SendAsync(request);
        if (response.IsSuccessStatusCode)
            return await response.Content.ReadFromJsonAsync<Payment>()
                   ?? throw new HttpRequestException("The payment could not be confirmed.");

        var error = await ReadErrorAsync(response);
        throw new HttpRequestException(error?.Message ?? "The payment could not be completed. Try again.");
    }

    public async Task<LeaseCancellation> PreviewCancelAsync(int leaseId)
    {
        using var request = await TenantRequestAsync(HttpMethod.Get, $"api/my-leases/{leaseId}/cancellation");
        return await SendCancelAsync(request);
    }

    public async Task<LeaseCancellation> CancelAsync(int leaseId)
    {
        using var request = await TenantRequestAsync(HttpMethod.Post, $"api/my-leases/{leaseId}/cancellation");
        return await SendCancelAsync(request);
    }

    private async Task<LeaseCancellation> SendCancelAsync(HttpRequestMessage request)
    {
        using var response = await http.SendAsync(request);
        if (response.IsSuccessStatusCode)
            return await response.Content.ReadFromJsonAsync<LeaseCancellation>()
                   ?? throw new HttpRequestException("The cancellation could not be confirmed.");

        var error = await ReadErrorAsync(response);
        throw new HttpRequestException(error?.Message ?? "The lease could not be cancelled. Try again.");
    }

    private async Task<HttpRequestMessage> TenantRequestAsync(HttpMethod method, string url)
    {
        var userId = await currentUser.GetIdAsync() ?? throw new HttpRequestException("Sign in as a tenant.");
        var request = new HttpRequestMessage(method, url);
        request.Headers.Add("X-User-Id", userId.ToString());
        return request;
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
