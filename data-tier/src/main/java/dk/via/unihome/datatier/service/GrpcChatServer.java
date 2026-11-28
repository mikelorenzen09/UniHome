package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatMessageRecord;
import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;

import java.util.function.Supplier;

@GrpcService
public class GrpcChatServer extends ChatServiceGrpc.ChatServiceImplBase {
    private static final Logger LOG = LoggerFactory.getLogger(GrpcChatServer.class);

    private final ChatService chat;

    public GrpcChatServer(ChatService chat) {
        this.chat = chat;
    }

    @Override
    public void getContacts(GetContactsRequest request, StreamObserver<GetContactsResponse> observer) {
        respond(observer, () -> {
            var response = GetContactsResponse.newBuilder();
            for (var c : chat.getContacts(request.getUserId())) {
                response.addContacts(ChatContact.newBuilder()
                        .setLeaseId(c.getLeaseId()).setContactId(c.getContactId())
                        .setFirstName(c.getFirstName()).setLastName(c.getLastName()).setRole(c.getRole())
                        .setListingTitle(c.getListingTitle()).setUnitName(c.getUnitName())
                        .setUnreadCount(c.getUnreadCount())
                        .setLastMessage(nullToEmpty(c.getLastMessage()))
                        .setLastMessageAt(nullToEmpty(c.getLastMessageAt())));
            }
            return response.build();
        });
    }

    @Override
    public void getUnreadCount(GetUnreadCountRequest request, StreamObserver<GetUnreadCountResponse> observer) {
        respond(observer, () -> GetUnreadCountResponse.newBuilder()
                .setCount(chat.getUnreadCount(request.getUserId())).build());
    }

    @Override
    public void getMessages(GetMessagesRequest request, StreamObserver<GetMessagesResponse> observer) {
        respond(observer, () -> {
            var response = GetMessagesResponse.newBuilder();
            chat.getMessages(request.getLeaseId(), request.getUserId(), request.getLimit(), request.getBeforeId())
                    .forEach(m -> response.addMessages(toProto(m)));
            return response.build();
        });
    }

    @Override
    public void sendMessage(SendMessageRequest request, StreamObserver<ChatMessage> observer) {
        respond(observer, () -> {
            ChatMessageRecord saved = chat.sendMessage(request.getLeaseId(), request.getSenderId(), request.getContent());
            LOG.info("Message [{}] stored in lease [{}]", saved.id(), saved.leaseId());
            return toProto(saved);
        });
    }

    @Override
    public void markConversationRead(MarkConversationReadRequest request,
                                     StreamObserver<MarkConversationReadResponse> observer) {
        respond(observer, () -> MarkConversationReadResponse.newBuilder()
                .setMarked(chat.markConversationRead(request.getLeaseId(), request.getUserId())).build());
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

    private static ChatMessage toProto(ChatMessageRecord m) {
        return ChatMessage.newBuilder()
                .setId(m.id()).setLeaseId(m.leaseId()).setSenderId(m.senderId())
                .setRecipientId(m.recipientId()).setContent(m.content())
                .setSentAt(m.sentAt().toString()).setRead(m.read())
                .build();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
