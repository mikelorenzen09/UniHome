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

    // one page of published listings, newest first (pages start at 1)
    public async Task<ListingPage> GetListingsPageAsync(int page, int pageSize)
    {
        return await http.GetFromJsonAsync<ListingPage>($"api/listings/page?page={page}&size={pageSize}")
               ?? new ListingPage([], page, pageSize, 0, 0);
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
