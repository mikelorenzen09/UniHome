using System.Net;
using Presentation.Models;

namespace Presentation.Services;

// calls the application tier REST API
public class ListingService(HttpClient http, ICurrentUser currentUser)
{
    public async Task<List<Listing>> GetListingsAsync()
    {
        return await http.GetFromJsonAsync<List<Listing>>("api/listings") ?? [];
    }

    // the listings the signed-in landlord has posted; the landlord id comes from the login cookie
    public async Task<List<Listing>> GetMyListingsAsync()
    {
        var landlordId = await currentUser.GetIdAsync()
                         ?? throw new HttpRequestException("Sign in as a landlord to see your listings.");
        using var request = new HttpRequestMessage(HttpMethod.Get, "api/my-listings");
        request.Headers.Add("X-User-Id", landlordId.ToString());
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<Listing>>() ?? [];
    }

    public async Task<CreateListingResult> CreateListingAsync(CreateListingRequest listing)
    {
        HttpResponseMessage response;
        try
        {
            response = await http.PostAsJsonAsync("api/listings", listing);
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            // the request may have reached the server, so we can't say whether it was saved
            return new CreateListingResult.NotConfirmed();
        }

        if (response.IsSuccessStatusCode)
        {
            var created = await response.Content.ReadFromJsonAsync<Listing>();
            return created is null ? new CreateListingResult.NotConfirmed() : new CreateListingResult.Published(created);
        }

        var error = await ReadErrorAsync(response);
        return response.StatusCode switch
        {
            HttpStatusCode.BadRequest => new CreateListingResult.Invalid(error?.Message ?? "Some details must be corrected.", error?.Errors ?? []),
            HttpStatusCode.Forbidden => new CreateListingResult.Refused(error?.Message ?? "Only landlords can publish listings."),
            _ => new CreateListingResult.NotConfirmed()
        };
    }

    public async Task<CreateListingResult> UpdateListingAsync(int listingId, CreateListingRequest listing)
    {
        HttpResponseMessage response;
        try
        {
            using var request = await LandlordRequestAsync(HttpMethod.Put, $"api/my-listings/{listingId}");
            request.Content = JsonContent.Create(listing);
            response = await http.SendAsync(request);
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            return new CreateListingResult.NotConfirmed();
        }

        if (response.IsSuccessStatusCode)
        {
            var saved = await response.Content.ReadFromJsonAsync<Listing>();
            return saved is null ? new CreateListingResult.NotConfirmed() : new CreateListingResult.Published(saved);
        }

        var error = await ReadErrorAsync(response);
        return response.StatusCode switch
        {
            HttpStatusCode.BadRequest => new CreateListingResult.Invalid(error?.Message ?? "Some details must be corrected.", error?.Errors ?? []),
            HttpStatusCode.Forbidden or HttpStatusCode.NotFound =>
                new CreateListingResult.Refused(error?.Message ?? "This listing can't be changed."),
            _ => new CreateListingResult.NotConfirmed()
        };
    }

    public async Task<string?> DeleteListingAsync(int listingId)
    {
        try
        {
            using var request = await LandlordRequestAsync(HttpMethod.Delete, $"api/my-listings/{listingId}");
            using var response = await http.SendAsync(request);
            if (response.IsSuccessStatusCode) return null;
            var error = await ReadErrorAsync(response);
            return error?.Message ?? "The listing could not be deleted. Try again.";
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            return "The listing could not be deleted. Check that the application tier is running and try again.";
        }
    }

    private async Task<HttpRequestMessage> LandlordRequestAsync(HttpMethod method, string url)
    {
        var landlordId = await currentUser.GetIdAsync()
                         ?? throw new HttpRequestException("Sign in as a landlord to change your listings.");
        var request = new HttpRequestMessage(method, url);
        request.Headers.Add("X-User-Id", landlordId.ToString());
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

    private record ErrorResponse(string Message, List<FieldError> Errors);
}
