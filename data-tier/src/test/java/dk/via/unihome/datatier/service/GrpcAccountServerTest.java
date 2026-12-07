package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.CreateAccountRequest;
import dk.via.unihome.generated.FindAccountRequest;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GrpcAccountServerTest {

  private final AccountService accountService = mock(AccountService.class);
  private final GrpcAccountServer server = new GrpcAccountServer(accountService);

  @SuppressWarnings("unchecked")
  private final StreamObserver<Account> observer = mock(StreamObserver.class);

  private static CreateAccountRequest request(String email) {
    return CreateAccountRequest.newBuilder().setEmail(email).setPassword("secret1").setFirstName("Anna")
        .setLastName("Hansen").setPhone("12345678").setRole("TENANT").build();
  }

  private static AccountEntity anna() {
    AccountEntity account = new AccountEntity();
    account.setId(7);
    account.setEmail("anna@example.test");
    account.setPassword("secret1");
    account.setFirstName("Anna");
    account.setLastName("Hansen");
    account.setPhone("12345678");
    account.setRole("TENANT");
    return account;
  }

  private Status.Code errorCode() {
    var error = ArgumentCaptor.forClass(Throwable.class);
    verify(observer).onError(error.capture());
    return ((StatusRuntimeException) error.getValue()).getStatus().getCode();
  }

  @Test
  void validAccountIsSaved() {
    when(accountService.createAccount("anna@example.test", "secret1", "Anna", "Hansen", "12345678", "TENANT"))
        .thenReturn(anna());

    server.createAccount(request("anna@example.test"), observer);

    var reply = ArgumentCaptor.forClass(Account.class);
    verify(observer).onNext(reply.capture());
    assertEquals(7, reply.getValue().getId());
    assertEquals("TENANT", reply.getValue().getRole());
    verify(observer).onCompleted();
    verify(observer, never()).onError(any());
  }

  @Test
  void duplicateEmailIsRejected() {
    when(accountService.createAccount(any(), any(), any(), any(), any(), any()))
        .thenThrow(new EmailTakenException("anna@example.test"));

    server.createAccount(request("anna@example.test"), observer);

    assertEquals(Status.Code.ALREADY_EXISTS, errorCode());
    verify(observer, never()).onNext(any());
    verify(observer, never()).onCompleted();
  }

  @Test
  void accountIsFound() {
    when(accountService.findAccount("anna@example.test")).thenReturn(Optional.of(anna()));

    server.findAccount(FindAccountRequest.newBuilder().setEmail("anna@example.test").build(), observer);

    var reply = ArgumentCaptor.forClass(Account.class);
    verify(observer).onNext(reply.capture());
    assertEquals("anna@example.test", reply.getValue().getEmail());
    verify(observer).onCompleted();
  }

  @Test
  void unknownEmailIsNotFound() {
    when(accountService.findAccount("nobody@example.test")).thenReturn(Optional.empty());

    server.findAccount(FindAccountRequest.newBuilder().setEmail("nobody@example.test").build(), observer);

    assertEquals(Status.Code.NOT_FOUND, errorCode());
    verify(observer, never()).onNext(any());
  }
}