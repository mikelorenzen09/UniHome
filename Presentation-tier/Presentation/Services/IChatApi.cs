using Presentation.Models;

namespace Presentation.Services;

// What the UI needs from the chat backend. The current user is resolved by the implementation.
// Every method throws ChatApiException when the request cannot be completed.
public interface IChatApi
{
    Task<IReadOnlyList<ChatContact>> GetContactsAsync();
    Task<int> GetUnreadCountAsync();
    Task<IReadOnlyList<ChatMessage>> GetMessagesAsync(int conversationId);
    Task<ChatMessage> SendAsync(int conversationId, string content);
    Task MarkReadAsync(int conversationId);

    // System notifications, newest first
    Task<IReadOnlyList<Notification>> GetNotificationsAsync();
    Task<int> GetNotificationUnreadCountAsync();
    Task MarkNotificationsReadAsync();
}
