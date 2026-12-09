package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.generated.ChatMessage;
import dk.via.unihome.generated.GetMessagesRequest;
import dk.via.unihome.generated.GetMessagesResponse;
import dk.via.unihome.generated.SendMessageRequest;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GrpcChatServerTest {

    private final MessageService messages = mock(MessageService.class);
    private final GrpcChatServer server = new GrpcChatServer(messages);

    @SuppressWarnings("unchecked")
    private final StreamObserver<GetMessagesResponse> historyObserver = mock(StreamObserver.class);

    @SuppressWarnings("unchecked")
    private final StreamObserver<ChatMessage> sendObserver = mock(StreamObserver.class);

    private static ChatMessageRecord message(int id) {
        return new ChatMessageRecord(id, 7, 2, 1, "Message " + id, Instant.EPOCH, false);
    }

    private static GetMessagesRequest history() {
        return GetMessagesRequest.newBuilder().setLeaseId(7).setUserId(2).setLimit(50).build();
    }

    private static SendMessageRequest send(String content) {
        return SendMessageRequest.newBuilder().setLeaseId(7).setSenderId(2).setContent(content).build();
    }

    private List<Integer> sentIds() {
        var reply = ArgumentCaptor.forClass(GetMessagesResponse.class);
        verify(historyObserver).onNext(reply.capture());
        verify(historyObserver).onCompleted();
        return reply.getValue().getMessagesList().stream().map(ChatMessage::getId).toList();
    }

    @Test
    void emptyConversationGivesNoMessages() {
        when(messages.getMessages(7, 2, 50, 0)).thenReturn(List.of());

        server.getMessages(history(), historyObserver);

        assertEquals(List.of(), sentIds());
    }

    @Test
    void oneMessageIsSent() {
        when(messages.getMessages(7, 2, 50, 0)).thenReturn(List.of(message(9)));

        server.getMessages(history(), historyObserver);

        assertEquals(List.of(9), sentIds());
    }

    @Test
    void manyMessagesStayOldestFirst() {
        when(messages.getMessages(7, 2, 50, 0)).thenReturn(List.of(message(1), message(2), message(3)));

        server.getMessages(history(), historyObserver);

        assertEquals(List.of(1, 2, 3), sentIds());
    }

    @Test
    void sentMessageIsReturnedAsStored() {
        when(messages.sendMessage(7, 2, "Hello")).thenReturn(message(9));

        server.sendMessage(send("Hello"), sendObserver);

        var reply = ArgumentCaptor.forClass(ChatMessage.class);
        verify(sendObserver).onNext(reply.capture());
        verify(sendObserver).onCompleted();
        assertEquals(9, reply.getValue().getId());
        assertEquals(1, reply.getValue().getRecipientId());
    }

    @ParameterizedTest
    @CsvSource({"LEASE_NOT_FOUND, NOT_FOUND", "NOT_PARTICIPANT, PERMISSION_DENIED", "INVALID_CONTENT, INVALID_ARGUMENT"})
    void everyRefusalHasItsOwnStatus(ChatException.Reason reason, Status.Code expected) {
        when(messages.sendMessage(7, 2, "Hello")).thenThrow(new ChatException(reason, "refused"));

        server.sendMessage(send("Hello"), sendObserver);

        var error = ArgumentCaptor.forClass(Throwable.class);
        verify(sendObserver).onError(error.capture());
        verify(sendObserver, never()).onNext(any());
        verify(sendObserver, never()).onCompleted();
        assertEquals(expected, ((StatusRuntimeException) error.getValue()).getStatus().getCode());
    }
}
