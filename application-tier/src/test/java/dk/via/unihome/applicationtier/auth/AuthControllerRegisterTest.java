package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.CreateAccountRequest;
import io.grpc.CallOptions;
import io.grpc.ClientCall;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerRegisterTest {

  private AuthController controller;
  private int created;

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() {
    var channel = mock(ManagedChannel.class);
    when(channel.newCall(any(MethodDescriptor.class), any(CallOptions.class))).thenAnswer(call -> new ClientCall<Object, Object>() {
      private Listener<Object> listener;
      private CreateAccountRequest request;

      @Override
      public void start(Listener<Object> listener, Metadata headers) {
        this.listener = listener;
      }

      @Override
      public void request(int numMessages) {
      }

      @Override
      public void cancel(String message, Throwable cause) {
      }

      @Override
      public void halfClose() {
        created++;
        listener.onMessage(Account.newBuilder().setId(1).setEmail(request.getEmail()).setPassword(request.getPassword())
            .setFirstName(request.getFirstName()).setLastName(request.getLastName()).setRole(request.getRole()).build());
        listener.onClose(Status.OK, new Metadata());
      }

      @Override
      public void sendMessage(Object message) {
        request = (CreateAccountRequest) message;
      }
    });
    var channels = mock(GrpcChannelFactory.class);
    when(channels.createChannel("datatier")).thenReturn(channel);
    controller = new AuthController(channels);
  }

  private static AuthController.RegisterRequest request(String role, boolean studentStatus) {
    return new AuthController.RegisterRequest("anna@example.test", "secret1", "Anna", "Hansen", "", role, studentStatus);
  }

  @Test
  void tenantWithoutStudentStatusIsRejected() {
    var e = assertThrows(ResponseStatusException.class, () -> controller.register(request("TENANT", false)));
    assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    assertEquals(0, created);
  }

  @Test
  void tenantWithStudentStatusIsCreated() {
    assertEquals("TENANT", controller.register(request("TENANT", true)).role());
    assertEquals(1, created);
  }

  @Test
  void landlordDoesNotNeedStudentStatus() {
    assertEquals("LANDLORD", controller.register(request("LANDLORD", false)).role());
    assertEquals(1, created);
  }
}
