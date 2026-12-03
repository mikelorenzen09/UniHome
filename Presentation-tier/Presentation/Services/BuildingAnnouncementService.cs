using Presentation.Models;

namespace Presentation.Services;

public class BuildingAnnouncementService(HttpClient http, ICurrentUser currentUser)
{
    private const string AnnouncementsPath = "api/building-announcements";

    public Task<List<BuildingAnnouncement>> GetAnnouncementsAsync() => GetAsync(AnnouncementsPath);

    public Task<List<BuildingAnnouncement>> GetTenantFeedAsync() => GetAsync($"{AnnouncementsPath}/tenant-feed");

    private async Task<List<BuildingAnnouncement>> GetAsync(string path)
    {
        using var request = await CreateRequestAsync(HttpMethod.Get, path);
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<List<BuildingAnnouncement>>() ?? [];
    }

    public async Task<BuildingAnnouncement> PublishAsync(BuildingAnnouncementDraft draft)
    {
        using var request = await CreateRequestAsync(HttpMethod.Post, AnnouncementsPath);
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

    public async Task DeleteAsync(int announcementId)
    {
        using var request = await CreateRequestAsync(HttpMethod.Delete, $"{AnnouncementsPath}/{announcementId}");
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
    }

    private async Task<HttpRequestMessage> CreateRequestAsync(HttpMethod method, string path)
    {
        var userId = await currentUser.GetIdAsync()
                     ?? throw new HttpRequestException("Sign in to access building announcements.");
        var request = new HttpRequestMessage(method, path);
        request.Headers.Add("X-User-Id", userId.ToString());
        return request;
    }
}
