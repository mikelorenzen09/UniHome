package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.AccountRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AccountService {
  private final AccountRepository accounts;

  public AccountService(AccountRepository accounts) {
    this.accounts = accounts;
  }

  public AccountRecord createAccount(String email, String password, String firstName, String lastName,
      String phone, String role) {
    AccountEntity account = new AccountEntity();
    account.setEmail(email);
    account.setPassword(password);
    account.setFirstName(firstName);
    account.setLastName(lastName);
    account.setPhone(phone);
    account.setRole(role);
    try {
      return toRecord(accounts.saveAndFlush(account));
    } catch (DataIntegrityViolationException e) {
      throw new EmailTakenException(email);
    }
  }

  public Optional<AccountRecord> findAccount(String email) {
    return accounts.findByEmailIgnoreCase(email).map(AccountService::toRecord);
  }

  private static AccountRecord toRecord(AccountEntity account) {
    return new AccountRecord(account.getId(), account.getEmail(), account.getPassword(), account.getFirstName(),
        account.getLastName(), account.getPhone(), account.getRole());
  }
}