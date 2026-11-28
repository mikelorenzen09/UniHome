package dk.via.unihome.applicationtier.client;

import dk.via.unihome.applicationtier.chat.ChatDtos.ChatContactDto;
import dk.via.unihome.applicationtier.chat.ChatDtos.ChatMessageDto;
import dk.via.unihome.applicationtier.chat.ChatException;
import dk.via.unihome.applicationtier.chat.ChatException.Reason;
import dk.via.unihome.applicationtier.chat.ChatGateway;
import dk.via.unihome.generated.*;
import io.grpc.StatusRuntimeException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

// ChatGateway over gRPC. Each call has a deadline so a slow data tier cannot block REST requests,
// and gRPC errors are translated so nothing gRPC-specific leaves this class.
@Service
public class GrpcChatGateway implements ChatGateway {
  private static final long DEADLINE_SECONDS = 3;

  private final ChatServiceGrpc.ChatServiceBlockingStub stub;

  public GrpcChatGateway(ChatServiceGrpc.ChatServiceBlockingStub stub) {
    this.stub = stub;
  }

  @Override
  public List<ChatContactDto> getContacts(int userId) {
    return invoke(() -> call().getContacts(GetContactsRequest.newBuilder().setUserId(userId).build())
        .getContactsList().stream().map(GrpcChatGateway::toDto).toList());
  }

  @Override
  public int getUnreadCount(int userId) {
    return invoke(() -> call().getUnreadCount(GetUnreadCountRequest.newBuilder().setUserId(userId).build())
        .getCount());
  }

  @Override
  public List<ChatMessageDto> getMessages(int conversationId, int userId, int limit, int beforeId) {
    return invoke(() -> call().getMessages(GetMessagesRequest.newBuilder().setLeaseId(conversationId)
            .setUserId(userId).setLimit(limit).setBeforeId(beforeId).build())
        .getMessagesList().stream().map(GrpcChatGateway::toDto).toList());
  }

  @Override
  public ChatMessageDto sendMessage(int conversationId, int senderId, String content) {
    return invoke(() -> toDto(call().sendMessage(SendMessageRequest.newBuilder()
        .setLeaseId(conversationId).setSenderId(senderId).setContent(content).build())));
  }

  @Override
  public void markConversationRead(int conversationId, int userId) {
    invoke(() -> call().markConversationRead(MarkConversationReadRequest.newBuilder()
        .setLeaseId(conversationId).setUserId(userId).build()));
  }

  private ChatServiceGrpc.ChatServiceBlockingStub call() {
    return stub.withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private static <T> T invoke(Supplier<T> call) {
    try {
      return call.get();
    } catch (StatusRuntimeException e) {
      Reason reason = switch (e.getStatus().getCode()) {
        case NOT_FOUND -> Reason.NOT_FOUND;
        case PERMISSION_DENIED -> Reason.FORBIDDEN;
        case INVALID_ARGUMENT -> Reason.INVALID;
        case UNAVAILABLE -> Reason.UNAVAILABLE;
        case DEADLINE_EXCEEDED -> Reason.TIMEOUT;
        default -> Reason.FAILED;
      };
      String description = e.getStatus().getDescription();
      throw new ChatException(reason, description == null ? reason.name() : description, e);
    }
  }

  private static ChatContactDto toDto(ChatContact c) {
    return new ChatContactDto(c.getLeaseId(), c.getContactId(), c.getFirstName(), c.getLastName(), c.getRole(),
        c.getListingTitle(), c.getUnitName(), c.getUnreadCount(),
        emptyToNull(c.getLastMessage()), emptyToNull(c.getLastMessageAt()));
  }

  private static ChatMessageDto toDto(ChatMessage m) {
    return new ChatMessageDto(m.getId(), m.getLeaseId(), m.getSenderId(), m.getRecipientId(),
        m.getContent(), m.getSentAt(), m.getRead());
  }

  private static String emptyToNull(String value) {
    return value.isEmpty() ? null : value;
  }
}
