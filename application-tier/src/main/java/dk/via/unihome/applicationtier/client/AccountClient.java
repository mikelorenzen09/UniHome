package dk.via.unihome.applicationtier.client;

import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.AccountServiceGrpc;
import dk.via.unihome.generated.CreateAccountRequest;
import dk.via.unihome.generated.FindAccountRequest;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class AccountClient
{
  private static final long TIMEOUT_SECONDS = 5;

  private final AccountServiceGrpc.AccountServiceBlockingStub stub;

  public AccountClient(AccountServiceGrpc.AccountServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  private AccountServiceGrpc.AccountServiceBlockingStub withTimeout()
  {
    return stub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  public Account createAccount(String email, String password, String firstName, String lastName,
                               String phone, String role)
  {
    CreateAccountRequest request = CreateAccountRequest.newBuilder()
        .setEmail(email).setPassword(password)
        .setFirstName(firstName).setLastName(lastName)
        .setPhone(phone).setRole(role).build();
    return withTimeout().createAccount(request);
  }

  public Account findAccount(String email)
  {
    FindAccountRequest request = FindAccountRequest.newBuilder().setEmail(email).build();
    return withTimeout().findAccount(request);
  }
}
