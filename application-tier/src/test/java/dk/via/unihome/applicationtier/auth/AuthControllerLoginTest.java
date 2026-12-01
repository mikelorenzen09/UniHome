package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.FindAccountRequest;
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

// Login with a fake data-tier channel that knows one account; no network
class AuthControllerLoginTest {

  private AuthController controller;

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() {
    var channel = mock(ManagedChannel.class);
    when(channel.newCall(any(MethodDescriptor.class), any(CallOptions.class))).thenAnswer(call -> new ClientCall<Object, Object>() {
      private Listener<Object> listener;
      private String email;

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
        if (!"anna@example.test".equalsIgnoreCase(email)) {
          listener.onClose(Status.NOT_FOUND, new Metadata());
          return;
        }
        listener.onMessage(Account.newBuilder().setId(7).setEmail(email).setPassword("secret1")
            .setFirstName("Anna").setLastName("Hansen").setRole("TENANT").build());
        listener.onClose(Status.OK, new Metadata());
      }

      @Override
      public void sendMessage(Object message) {
        email = ((FindAccountRequest) message).getEmail();
      }
    });
    var channels = mock(GrpcChannelFactory.class);
    when(channels.createChannel("datatier")).thenReturn(channel);
    controller = new AuthController(channels);
  }

  private static void assertUnauthorized(org.junit.jupiter.api.function.Executable login) {
    var e = assertThrows(ResponseStatusException.class, login);
    assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
  }

  @Test
  void rightPasswordSucceeds() {
    var user = controller.login(new AuthController.LoginRequest("anna@example.test", "secret1"));

    assertEquals(7, user.id());
    assertEquals("TENANT", user.role());
  }

  @Test
  void wrongPasswordFails() {
    assertUnauthorized(() -> controller.login(new AuthController.LoginRequest("anna@example.test", "wrong")));
  }

  @Test
  void unknownEmailFails() {
    assertUnauthorized(() -> controller.login(new AuthController.LoginRequest("nobody@example.test", "secret1")));
  }
}
