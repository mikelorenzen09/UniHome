using System.Net;
using System.Net.Http.Headers;
using Presentation.Models;

namespace Presentation.Services;

// calls the application tier REST API
public class ListingService(HttpClient http, ICurrentUser currentUser)
{
    public async Task<List<Listing>> GetListingsAsync()
    {
        return await http.GetFromJsonAsync<List<Listing>>("api/listings") ?? [];
    }

    // one page of available listings, newest first (pages start at 1);
    // city keeps only listings whose city contains that text ("" for all cities),
    // maxPrice is the highest monthly total in DKK and moveIn a day the home must be free (null for any)
    public async Task<ListingPage> GetListingsPageAsync(int page, int pageSize, string city = "",
        int? maxPrice = null, DateOnly? moveIn = null)
    {
        var url = $"api/listings/page?page={page}&size={pageSize}&city={Uri.EscapeDataString(city)}";
        if (maxPrice != null) url += $"&maxPrice={maxPrice}";
        if (moveIn != null) url += $"&moveIn={moveIn:yyyy-MM-dd}";
        return await http.GetFromJsonAsync<ListingPage>(url) ?? new ListingPage([], page, pageSize, 0, 0);
    }

    // the cities that have published listings, for search suggestions
    public async Task<List<string>> GetCitiesAsync()
    {
        return await http.GetFromJsonAsync<List<string>>("api/listings/cities") ?? [];
    }

    public async Task<Listing?> GetListingAsync(int id)
    {
        using var response = await http.GetAsync($"api/listings/{id}");
        if (response.StatusCode == HttpStatusCode.NotFound) return null;
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<Listing>();
    }

    // the listings the signed-in landlord has posted; the landlord id comes from the login cookie
    public async Task<List<Listing>> GetMyListingsAsync()
    {
        using var request = await LandlordRequestAsync(HttpMethod.Get, "api/my-listings");
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<Listing>>() ?? [];
    }

    public async Task<CreateListingResult> CreateListingAsync(CreateListingRequest listing)
    {
        // the landlord is the signed-in user (login cookie), sent as the X-User-Id header
        if (await currentUser.GetIdAsync() is null)
            return new CreateListingResult.Refused("Sign in as a landlord to publish a listing.");

        HttpResponseMessage response;
        try
        {
            using var request = await LandlordRequestAsync(HttpMethod.Post, "api/listings");
            request.Content = JsonContent.Create(listing);
            response = await http.SendAsync(request);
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

    public async Task<bool> AddImageAsync(int listingId, byte[] data, string contentType, bool main)
    {
        var landlordId = await currentUser.GetIdAsync()
                         ?? throw new HttpRequestException("Sign in as a landlord to add images.");
        var file = new ByteArrayContent(data);
        file.Headers.ContentType = new MediaTypeHeaderValue(contentType);
        using var form = new MultipartFormDataContent();
        form.Add(file, "file", "image");
        form.Add(new StringContent(main ? "true" : "false"), "main");

        using var request = new HttpRequestMessage(HttpMethod.Post, $"api/listings/{listingId}/images");
        request.Headers.Add("X-User-Id", landlordId.ToString());
        request.Content = form;
        using var response = await http.SendAsync(request);
        return response.IsSuccessStatusCode;
    }

    public async Task<ListingImage?> GetImageAsync(int listingId, int imageId)
    {
        using var response = await http.GetAsync($"api/listings/{listingId}/images/{imageId}");
        if (response.StatusCode == HttpStatusCode.NotFound) return null;
        response.EnsureSuccessStatusCode();
        var data = await response.Content.ReadAsByteArrayAsync();
        return new ListingImage(data, response.Content.Headers.ContentType?.MediaType ?? "image/jpeg");
    }

    public async Task<bool> DeleteImageAsync(int listingId, int imageId)
    {
        using var request = await LandlordRequestAsync(HttpMethod.Delete, $"api/listings/{listingId}/images/{imageId}");
        using var response = await http.SendAsync(request);
        return response.IsSuccessStatusCode;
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
                         ?? throw new HttpRequestException("Sign in as a landlord to manage your listings.");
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
