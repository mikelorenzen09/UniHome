using Presentation.Models;

namespace Presentation.Services;

public class BuildingAnnouncementService(HttpClient http, ICurrentUser currentUser)
{
    public async Task<List<BuildingAnnouncement>> GetAnnouncementsAsync()
    {
        using var request = await CreateRequestAsync(HttpMethod.Get);
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<BuildingAnnouncement>>() ?? [];
    }

    public async Task<BuildingAnnouncement> PublishAsync(BuildingAnnouncementDraft draft)
    {
        using var request = await CreateRequestAsync(HttpMethod.Post);
        request.Content = JsonContent.Create(new {
            draft.ListingId,
            Title = draft.Title.Trim(),
            Message = draft.Message.Trim()
        });

        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<BuildingAnnouncement>()
               ?? throw new HttpRequestException("Publication could not be confirmed.");
    }

    private async Task<HttpRequestMessage> CreateRequestAsync(HttpMethod method)
    {
        var userId = await currentUser.GetIdAsync()
                     ?? throw new HttpRequestException("Sign in as a landlord to access building announcements.");
        var request = new HttpRequestMessage(method, "api/building-announcements");
        request.Headers.Add("X-User-Id", userId.ToString());
        return request;
    }
}
