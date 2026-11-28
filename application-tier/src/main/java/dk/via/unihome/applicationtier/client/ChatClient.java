package dk.via.unihome.applicationtier.client;

import dk.via.unihome.generated.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

// Wraps the generated chat stub. Each call gets a deadline so a slow data tier cannot block REST requests.
@Service
public class ChatClient {
  private static final long DEADLINE_SECONDS = 3;

  private final ChatServiceGrpc.ChatServiceBlockingStub stub;

  public ChatClient(ChatServiceGrpc.ChatServiceBlockingStub stub) {
    this.stub = stub;
  }

  private ChatServiceGrpc.ChatServiceBlockingStub call() {
    return stub.withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  public List<ChatContact> getContacts(int userId) {
    return call().getContacts(GetContactsRequest.newBuilder().setUserId(userId).build()).getContactsList();
  }

  public int getUnreadCount(int userId) {
    return call().getUnreadCount(GetUnreadCountRequest.newBuilder().setUserId(userId).build()).getCount();
  }

  public List<ChatMessage> getMessages(int leaseId, int userId, int limit, int beforeId) {
    return call().getMessages(GetMessagesRequest.newBuilder().setLeaseId(leaseId).setUserId(userId)
        .setLimit(limit).setBeforeId(beforeId).build()).getMessagesList();
  }

  public ChatMessage sendMessage(int leaseId, int senderId, String content) {
    return call().sendMessage(SendMessageRequest.newBuilder()
        .setLeaseId(leaseId).setSenderId(senderId).setContent(content).build());
  }

  public void markConversationRead(int leaseId, int userId) {
    call().markConversationRead(MarkConversationReadRequest.newBuilder()
        .setLeaseId(leaseId).setUserId(userId).build());
  }
}
