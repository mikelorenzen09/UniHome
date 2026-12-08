package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.applicationtier.client.AccountClient;
import dk.via.unihome.generated.Account;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerRegisterTest {

  private final AccountClient accountClient = mock(AccountClient.class);
  private final AuthController controller = new AuthController(new AuthServiceImpl(accountClient));

  private static RegisterRequestDto request(String email, String role, boolean studentStatus) {
    return new RegisterRequestDto(email, "secret1", "Anna", "Hansen", null, role, studentStatus);
  }

  private void accountIsSavedAs(String role) {
    when(accountClient.createAccount("anna@example.test", "secret1", "Anna", "Hansen", "", role))
        .thenReturn(Account.newBuilder().setId(1).setRole(role).build());
  }

  private HttpStatus registerError(RegisterRequestDto request) {
    var e = assertThrows(ResponseStatusException.class, () -> controller.register(request));
    return HttpStatus.valueOf(e.getStatusCode().value());
  }

  @Test
  void tenantWithoutStudentStatusIsRejected() {
    assertEquals(HttpStatus.BAD_REQUEST, registerError(request("anna@example.test", "TENANT", false)));
    verifyNoInteractions(accountClient);
  }

  @Test
  void tenantWithStudentStatusIsCreated() {
    accountIsSavedAs("TENANT");

    assertEquals("TENANT", controller.register(request(" Anna@Example.test ", "TENANT", true)).role());
  }

  @Test
  void landlordDoesNotNeedStudentStatus() {
    accountIsSavedAs("LANDLORD");

    assertEquals("LANDLORD", controller.register(request("anna@example.test", "LANDLORD", false)).role());
  }

  @Test
  void invalidEmailOrRoleIsRejected() {
    assertEquals(HttpStatus.BAD_REQUEST, registerError(request("anna@example", "LANDLORD", false)));
    assertEquals(HttpStatus.BAD_REQUEST, registerError(request("anna@example.test", "ADMIN", true)));
    verifyNoInteractions(accountClient);
  }

  @Test
  void takenEmailIsAConflict() {
    when(accountClient.createAccount(any(), any(), any(), any(), any(), any()))
        .thenThrow(Status.ALREADY_EXISTS.asRuntimeException());

    assertEquals(HttpStatus.CONFLICT, registerError(request("anna@example.test", "LANDLORD", false)));
  }
}
