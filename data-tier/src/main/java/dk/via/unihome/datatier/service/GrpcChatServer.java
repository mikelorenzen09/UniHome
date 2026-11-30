package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;

import java.util.function.Supplier;

// gRPC entry point for chat: translates requests to MessageService calls and errors to gRPC statuses.
@GrpcService
public class GrpcChatServer extends ChatServiceGrpc.ChatServiceImplBase {
    private static final Logger LOG = LoggerFactory.getLogger(GrpcChatServer.class);

    private final MessageService messages;

    public GrpcChatServer(MessageService messages) {
        this.messages = messages;
    }

    @Override
    public void getContacts(GetContactsRequest request, StreamObserver<GetContactsResponse> observer) {
        respond(observer, () -> {
            var response = GetContactsResponse.newBuilder();
            messages.getContacts(request.getUserId()).forEach(c -> response.addContacts(ChatProtoMapper.toProto(c)));
            return response.build();
        });
    }

    @Override
    public void getUnreadCount(GetUnreadCountRequest request, StreamObserver<GetUnreadCountResponse> observer) {
        respond(observer, () -> GetUnreadCountResponse.newBuilder()
                .setCount(messages.getUnreadCount(request.getUserId())).build());
    }

    @Override
    public void getMessages(GetMessagesRequest request, StreamObserver<GetMessagesResponse> observer) {
        respond(observer, () -> {
            var response = GetMessagesResponse.newBuilder();
            messages.getMessages(request.getLeaseId(), request.getUserId(), request.getLimit(), request.getBeforeId())
                    .forEach(m -> response.addMessages(ChatProtoMapper.toProto(m)));
            return response.build();
        });
    }

    @Override
    public void sendMessage(SendMessageRequest request, StreamObserver<ChatMessage> observer) {
        respond(observer, () -> {
            ChatMessageRecord saved = messages.sendMessage(request.getLeaseId(), request.getSenderId(), request.getContent());
            LOG.info("Message [{}] stored in lease [{}]", saved.id(), saved.leaseId());
            return ChatProtoMapper.toProto(saved);
        });
    }

    @Override
    public void markConversationRead(MarkConversationReadRequest request,
                                     StreamObserver<MarkConversationReadResponse> observer) {
        respond(observer, () -> MarkConversationReadResponse.newBuilder()
                .setMarked(messages.markConversationRead(request.getLeaseId(), request.getUserId())).build());
    }

    private static <T> void respond(StreamObserver<T> observer, Supplier<T> call) {
        try {
            observer.onNext(call.get());
            observer.onCompleted();
        } catch (ChatException e) {
            Status status = switch (e.reason()) {
                case LEASE_NOT_FOUND -> Status.NOT_FOUND;
                case NOT_PARTICIPANT -> Status.PERMISSION_DENIED;
                case INVALID_CONTENT -> Status.INVALID_ARGUMENT;
            };
            observer.onError(status.withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
