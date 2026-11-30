namespace Presentation.Models;

public record ChatContact(int LeaseId, int ContactId, string FirstName, string LastName, string Role,
    string ListingTitle, string UnitName, int UnreadCount, string? LastMessage, DateTimeOffset? LastMessageAt);

public record ChatMessage(int Id, int LeaseId, int SenderId, int RecipientId,
    string Content, DateTimeOffset SentAt, bool Read);

public record UnreadCount(int Count);

// Same JSON as the Java MessageSentEvent record, received from RabbitMQ.
public record MessageSentEvent(int MessageId, int LeaseId, int SenderId, int RecipientId,
    string Content, DateTimeOffset SentAt);
