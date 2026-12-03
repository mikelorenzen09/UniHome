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
