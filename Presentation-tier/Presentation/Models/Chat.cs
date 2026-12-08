namespace Presentation.Models;

public record ChatContact(int LeaseId, int ContactId, string FirstName, string LastName, string Role,
    string ListingTitle, string UnitName, int UnreadCount, string? LastMessage, DateTimeOffset? LastMessageAt);

public record ChatMessage(int Id, int LeaseId, int SenderId, int RecipientId,
    string Content, DateTimeOffset SentAt, bool Read);

public record UnreadCount(int Count);

// A system notification shown in the chat widget, e.g. a saved apartment that is free again (FR17).
public record Notification(int Id, int ListingId, string Content, DateTimeOffset CreatedAt, bool Read);

// Same JSON as the Java NotificationsCreatedEvent record, received from RabbitMQ with message type "NotificationsCreated".
public record NotificationsCreatedEvent(int ListingId, IReadOnlyList<int> TenantIds);

// Same JSON as the Java MessageSentEvent record, received from RabbitMQ.
public record MessageSentEvent(int MessageId, int LeaseId, int SenderId, int RecipientId,
    string Content, DateTimeOffset SentAt);
