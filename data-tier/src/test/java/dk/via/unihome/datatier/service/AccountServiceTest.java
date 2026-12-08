package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.AccountRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountServiceTest {

  private final AccountRepository accounts = mock(AccountRepository.class);
  private final AccountService service = new AccountService(accounts);

  @Test
  void createAccountSavesAllFields() {
    when(accounts.saveAndFlush(any(AccountEntity.class))).thenAnswer(call -> {
      AccountEntity saved = call.getArgument(0);
      saved.setId(7);
      return saved;
    });

    var account = service.createAccount("anna@example.test", "secret1", "Anna", "Hansen", "12345678", "TENANT");

    assertEquals(new AccountRecord(7, "anna@example.test", "secret1", "Anna", "Hansen", "12345678", "TENANT"),
        account);
  }

  @Test
  void duplicateEmailThrows() {
    when(accounts.saveAndFlush(any(AccountEntity.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

    assertThrows(EmailTakenException.class,
        () -> service.createAccount("anna@example.test", "secret1", "Anna", "Hansen", "12345678", "TENANT"));
  }

  @Test
  void findAccountUsesEmailLookup() {
    AccountEntity anna = new AccountEntity();
    anna.setId(7);
    when(accounts.findByEmailIgnoreCase("Anna@Example.test")).thenReturn(Optional.of(anna));

    assertEquals(7, service.findAccount("Anna@Example.test").orElseThrow().id());
    assertTrue(service.findAccount("nobody@example.test").isEmpty());
  }
}
