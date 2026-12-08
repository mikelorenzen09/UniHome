package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.applicationtier.client.AccountClient;
import dk.via.unihome.generated.Account;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerLoginTest {

  private final AccountClient accountClient = mock(AccountClient.class);
  private final AuthController controller = new AuthController(new AuthServiceImpl(accountClient));

  private void annaHasPassword(String password) {
    when(accountClient.findAccount("anna@example.test")).thenReturn(Account.newBuilder().setId(7)
        .setEmail("anna@example.test").setPassword(password).setFirstName("Anna").setLastName("Hansen")
        .setRole("TENANT").build());
  }

  private void assertUnauthorized(String email, String password) {
    var e = assertThrows(ResponseStatusException.class,
        () -> controller.login(new LoginRequestDto(email, password)));
    assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
  }

  @Test
  void rightPasswordSucceeds() {
    annaHasPassword("secret1");

    var user = controller.login(new LoginRequestDto(" anna@example.test ", "secret1"));

    assertEquals(7, user.id());
    assertEquals("TENANT", user.role());
  }

  @Test
  void wrongPasswordFails() {
    annaHasPassword("secret1");

    assertUnauthorized("anna@example.test", "wrong");
  }

  @Test
  void exampleAccountCannotLogIn() {
    annaHasPassword("!NO_LOGIN!");

    assertUnauthorized("anna@example.test", "!NO_LOGIN!");
  }

  @Test
  void unknownEmailFails() {
    when(accountClient.findAccount("nobody@example.test")).thenThrow(Status.NOT_FOUND.asRuntimeException());

    assertUnauthorized("nobody@example.test", "secret1");
  }

  @Test
  void missingPasswordFails() {
    assertUnauthorized("anna@example.test", null);
  }
}
