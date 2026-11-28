using Presentation.Models;

namespace Presentation.Services;

// Calls the application tier chat REST API. The user id comes from the server-side login, never from the browser.
public class ChatService(HttpClient http)
{
    public async Task<List<ChatContact>> GetContactsAsync(int userId) =>
        await SendAsync<List<ChatContact>>(Build(HttpMethod.Get, "api/chat/contacts", userId)) ?? [];

    public async Task<int> GetUnreadCountAsync(int userId) =>
        (await SendAsync<UnreadCount>(Build(HttpMethod.Get, "api/chat/unread-count", userId)))?.Count ?? 0;

    public async Task<List<ChatMessage>> GetMessagesAsync(int userId, int leaseId) =>
        await SendAsync<List<ChatMessage>>(
            Build(HttpMethod.Get, $"api/chat/conversations/{leaseId}/messages?limit=50", userId)) ?? [];

    public async Task<ChatMessage?> SendMessageAsync(int userId, int leaseId, string content)
    {
        var request = Build(HttpMethod.Post, $"api/chat/conversations/{leaseId}/messages", userId);
        request.Content = JsonContent.Create(new { content });
        return await SendAsync<ChatMessage>(request);
    }

    public async Task MarkReadAsync(int userId, int leaseId)
    {
        using var response = await http.SendAsync(
            Build(HttpMethod.Put, $"api/chat/conversations/{leaseId}/read", userId));
        response.EnsureSuccessStatusCode();
    }

    private async Task<T?> SendAsync<T>(HttpRequestMessage request)
    {
        using var response = await http.SendAsync(request);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<T>();
    }

    private static HttpRequestMessage Build(HttpMethod method, string url, int userId)
    {
        var request = new HttpRequestMessage(method, url);
        request.Headers.Add("X-User-Id", userId.ToString());
        return request;
    }
}
