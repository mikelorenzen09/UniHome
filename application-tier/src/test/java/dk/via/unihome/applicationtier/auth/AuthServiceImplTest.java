package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.applicationtier.client.AccountClient;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import dk.via.unihome.generated.Account;
import io.grpc.Status;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

  private static final String DOMAIN = "@example.test";

  private final AccountClient accountClient = mock(AccountClient.class);
  private final AuthService authService = new AuthServiceImpl(accountClient);

  private static RegisterRequestDto landlord(String email, String password, String phone) {
    return new RegisterRequestDto(email, password, "Anna", "Hansen", phone, "LANDLORD", false);
  }

  private static String emailOfLength(int length) {
    return "a".repeat(length - DOMAIN.length()) + DOMAIN;
  }

  private static Account account(String password) {
    return Account.newBuilder().setId(7).setEmail("anna" + DOMAIN).setPassword(password)
        .setFirstName("Anna").setLastName("Hansen").setRole("TENANT").build();
  }

  private void accountIsCreated() {
    when(accountClient.createAccount(any(), any(), any(), any(), any(), any())).thenReturn(account("secret1"));
  }

  @Test
  void emailIsTrimmedAndLowercasedAndNamesAreTrimmed() {
    accountIsCreated();

    authService.register(new RegisterRequestDto("  Anna@Example.TEST ", "secret1", " Anna ", " Hansen ", null,
        "LANDLORD", false));

    verify(accountClient).createAccount("anna@example.test", "secret1", "Anna", "Hansen", "", "LANDLORD");
  }

  @Test
  void emailOf255CharactersIsAccepted() {
    accountIsCreated();

    assertEquals(7, authService.register(landlord(emailOfLength(255), "secret1", null)).id());
  }

  @Test
  void emailOf256CharactersIsRejected() {
    assertThrows(InvalidAccountException.class,
        () -> authService.register(landlord(emailOfLength(256), "secret1", null)));
    verifyNoInteractions(accountClient);
  }

  @Test
  void danishAndInternationalPhonesAreAccepted() {
    accountIsCreated();

    authService.register(landlord("anna" + DOMAIN, "secret1", "+45 12 34 56 78"));
    authService.register(landlord("anna" + DOMAIN, "secret1", "12345678"));
    authService.register(landlord("anna" + DOMAIN, "secret1", "0045 12345678"));
    authService.register(landlord("anna" + DOMAIN, "secret1", "+4670123456"));

    verify(accountClient).createAccount(anyString(), anyString(), anyString(), anyString(), eq("+45 12 34 56 78"),
        anyString());
  }

  @Test
  void emptyPhoneIsAccepted() {
    accountIsCreated();

    authService.register(landlord("anna" + DOMAIN, "secret1", ""));

    verify(accountClient).createAccount("anna" + DOMAIN, "secret1", "Anna", "Hansen", "", "LANDLORD");
  }

  @Test
  void invalidPhonesAreRejected() {
    for (var phone : new String[] {"1", "1234567", "12ab5678", "+45 1234", "123456789", "+" + "1".repeat(16)}) {
      assertThrows(InvalidAccountException.class,
          () -> authService.register(landlord("anna" + DOMAIN, "secret1", phone)));
    }
    verifyNoInteractions(accountClient);
  }

  @Test
  void emptyOrBlankPasswordIsRejected() {
    assertThrows(InvalidAccountException.class, () -> authService.register(landlord("anna" + DOMAIN, "", null)));
    assertThrows(InvalidAccountException.class, () -> authService.register(landlord("anna" + DOMAIN, "   ", null)));
    verifyNoInteractions(accountClient);
  }

  @Test
  void missingRequestFieldsAreRejected() {
    assertThrows(InvalidAccountException.class, () -> authService.register(landlord(null, "secret1", null)));
    assertThrows(InvalidAccountException.class, () -> authService.register(
        new RegisterRequestDto("anna" + DOMAIN, "secret1", null, "Hansen", null, "LANDLORD", false)));
  }

  @Test
  void unknownRoleIsRejected() {
    assertThrows(InvalidAccountException.class, () -> authService.register(
        new RegisterRequestDto("anna" + DOMAIN, "secret1", "Anna", "Hansen", null, "ADMIN", true)));
  }

  @Test
  void dataTierDownDuringRegisterIsNotReportedAsATakenEmail() {
    when(accountClient.createAccount(any(), any(), any(), any(), any(), any()))
        .thenThrow(Status.UNAVAILABLE.asRuntimeException());

    assertThrows(DataTierUnavailableException.class,
        () -> authService.register(landlord("anna" + DOMAIN, "secret1", null)));
  }

  @Test
  void loginTrimsTheEmailAndReturnsTheUserWithoutThePassword() {
    when(accountClient.findAccount("anna" + DOMAIN)).thenReturn(account("secret1"));

    var user = authService.login(new LoginRequestDto(" anna" + DOMAIN + " ", "secret1"));

    assertEquals(new UserDto(7, "anna" + DOMAIN, "Anna", "Hansen", "TENANT"), user);
  }

  @Test
  void passwordIsCaseSensitive() {
    when(accountClient.findAccount("anna" + DOMAIN)).thenReturn(account("secret1"));

    assertThrows(InvalidLoginException.class,
        () -> authService.login(new LoginRequestDto("anna" + DOMAIN, "SECRET1")));
  }

  @Test
  void loginWithoutEmailFailsWithoutAskingTheDataTier() {
    assertThrows(InvalidLoginException.class, () -> authService.login(new LoginRequestDto(null, "secret1")));
    verifyNoInteractions(accountClient);
  }

  @Test
  void dataTierDownDuringLoginIsNotReportedAsAWrongPassword() {
    when(accountClient.findAccount(any())).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    assertThrows(DataTierUnavailableException.class,
        () -> authService.login(new LoginRequestDto("anna" + DOMAIN, "secret1")));
  }
}
