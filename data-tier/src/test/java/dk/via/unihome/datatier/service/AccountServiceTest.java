package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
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
    when(accounts.saveAndFlush(any(AccountEntity.class))).thenAnswer(call -> call.getArgument(0));

    AccountEntity account = service.createAccount("anna@example.test", "secret1", "Anna", "Hansen",
        "12345678", "TENANT");

    assertEquals("anna@example.test", account.getEmail());
    assertEquals("secret1", account.getPassword());
    assertEquals("Anna", account.getFirstName());
    assertEquals("Hansen", account.getLastName());
    assertEquals("12345678", account.getPhone());
    assertEquals("TENANT", account.getRole());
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
    when(accounts.findByEmailIgnoreCase("Anna@Example.test")).thenReturn(Optional.of(anna));

    assertSame(anna, service.findAccount("Anna@Example.test").orElseThrow());
    assertTrue(service.findAccount("nobody@example.test").isEmpty());
  }
}