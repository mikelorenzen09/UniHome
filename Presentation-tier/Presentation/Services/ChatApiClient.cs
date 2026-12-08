using Presentation.Models;

namespace Presentation.Services;

// IChatApi over the application tier's REST API. The user id comes from the server-side login, never from the browser.
public sealed class ChatApiClient(HttpClient http, ICurrentUser currentUser) : IChatApi
{
    public async Task<IReadOnlyList<ChatContact>> GetContactsAsync() =>
        await ReadAsync<List<ChatContact>>(HttpMethod.Get, "api/chat/contacts") ?? [];

    public async Task<int> GetUnreadCountAsync() =>
        (await ReadAsync<UnreadCount>(HttpMethod.Get, "api/chat/unread-count"))?.Count ?? 0;

    public async Task<IReadOnlyList<ChatMessage>> GetMessagesAsync(int conversationId) =>
        await ReadAsync<List<ChatMessage>>(HttpMethod.Get, $"api/chat/conversations/{conversationId}/messages?limit=50") ?? [];

    public async Task<ChatMessage> SendAsync(int conversationId, string content) =>
        await ReadAsync<ChatMessage>(HttpMethod.Post, $"api/chat/conversations/{conversationId}/messages", new { content })
        ?? throw new ChatApiException("The chat service returned no message.");

    public async Task MarkReadAsync(int conversationId)
    {
        using var response = await SendRequestAsync(HttpMethod.Put, $"api/chat/conversations/{conversationId}/read", null);
    }

    public async Task<IReadOnlyList<Notification>> GetNotificationsAsync() =>
        await ReadAsync<List<Notification>>(HttpMethod.Get, "api/notifications") ?? [];

    public async Task<int> GetNotificationUnreadCountAsync() =>
        (await ReadAsync<UnreadCount>(HttpMethod.Get, "api/notifications/unread-count"))?.Count ?? 0;

    public async Task MarkNotificationsReadAsync()
    {
        using var response = await SendRequestAsync(HttpMethod.Put, "api/notifications/read", null);
    }

    private async Task<T?> ReadAsync<T>(HttpMethod method, string url, object? body = null)
    {
        using var response = await SendRequestAsync(method, url, body);
        try
        {
            return await response.Content.ReadFromJsonAsync<T>();
        }
        catch (System.Text.Json.JsonException e)
        {
            throw new ChatApiException("The chat service sent an unexpected response.", e);
        }
    }

    private async Task<HttpResponseMessage> SendRequestAsync(HttpMethod method, string url, object? body)
    {
        var userId = await currentUser.GetIdAsync() ?? throw new ChatApiException("Not signed in.");
        using var request = new HttpRequestMessage(method, url);
        request.Headers.Add("X-User-Id", userId.ToString());
        if (body is not null) request.Content = JsonContent.Create(body);

        HttpResponseMessage response;
        try
        {
            response = await http.SendAsync(request);
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            throw new ChatApiException("The chat service is unreachable.", e);
        }

        if (!response.IsSuccessStatusCode)
        {
            var status = (int)response.StatusCode;
            response.Dispose();
            throw new ChatApiException($"The chat request failed ({status}).");
        }
        return response;
    }
}
