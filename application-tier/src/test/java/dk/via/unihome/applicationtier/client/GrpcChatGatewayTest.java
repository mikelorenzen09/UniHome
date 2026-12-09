package dk.via.unihome.applicationtier.client;

import dk.via.unihome.applicationtier.chat.ChatException;
import dk.via.unihome.applicationtier.chat.ChatException.Reason;
import dk.via.unihome.applicationtier.chat.ChatGateway;
import dk.via.unihome.generated.ChatContact;
import dk.via.unihome.generated.ChatServiceGrpc;
import dk.via.unihome.generated.GetContactsResponse;
import dk.via.unihome.generated.GetUnreadCountResponse;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class GrpcChatGatewayTest {

  private final ChatServiceGrpc.ChatServiceBlockingStub stub = mock(ChatServiceGrpc.ChatServiceBlockingStub.class);
  private final ChatGateway gateway = new GrpcChatGateway(stub);

  @BeforeEach
  void everyCallHasADeadline() {
    when(stub.withDeadlineAfter(anyLong(), any())).thenReturn(stub);
  }

  private ChatException sendFailsWith(Status status) {
    when(stub.sendMessage(any())).thenThrow(status.asRuntimeException());
    return assertThrows(ChatException.class, () -> gateway.sendMessage(7, 2, "Hello"));
  }

  @ParameterizedTest
  @CsvSource({"NOT_FOUND, NOT_FOUND", "PERMISSION_DENIED, FORBIDDEN", "INVALID_ARGUMENT, INVALID",
      "UNAVAILABLE, UNAVAILABLE", "DEADLINE_EXCEEDED, TIMEOUT", "INTERNAL, FAILED", "UNKNOWN, FAILED"})
  void everyGrpcErrorBecomesAChatError(Status.Code code, Reason expected) {
    assertEquals(expected, sendFailsWith(Status.fromCode(code)).reason());
  }

  @Test
  void theDataTiersMessageIsKept() {
    var error = sendFailsWith(Status.INVALID_ARGUMENT.withDescription("Message is too long"));

    assertEquals("Message is too long", error.getMessage());
  }

  @Test
  void anErrorWithoutAMessageIsNamedByItsReason() {
    assertEquals("UNAVAILABLE", sendFailsWith(Status.UNAVAILABLE).getMessage());
  }

  @Test
  void callsHaveADeadlineSoAHangingDataTierCannotBlockTheRequest() {
    when(stub.getUnreadCount(any())).thenReturn(GetUnreadCountResponse.newBuilder().setCount(3).build());

    assertEquals(3, gateway.getUnreadCount(2));
    verify(stub).withDeadlineAfter(eq(3L), any());
  }

  @Test
  void contactWithoutMessagesHasNoLastMessage() {
    when(stub.getContacts(any())).thenReturn(GetContactsResponse.newBuilder()
        .addContacts(ChatContact.newBuilder().setLeaseId(7).setContactId(1).setFirstName("Example")).build());

    var contact = gateway.getContacts(2).get(0);

    assertNull(contact.lastMessage());
    assertNull(contact.lastMessageAt());
  }
}
