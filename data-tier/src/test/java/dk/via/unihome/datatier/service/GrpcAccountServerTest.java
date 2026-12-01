package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.CreateAccountRequest;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// No database: the account repository is a mock
class GrpcAccountServerTest {

  private final AccountRepository accounts = mock(AccountRepository.class);
  private final GrpcAccountServer server = new GrpcAccountServer(accounts);

  @SuppressWarnings("unchecked")
  private final StreamObserver<Account> observer = mock(StreamObserver.class);

  private static CreateAccountRequest request(String email) {
    return CreateAccountRequest.newBuilder().setEmail(email).setPassword("secret1").setFirstName("Anna")
        .setLastName("Hansen").setPhone("12345678").setRole("TENANT").build();
  }

  @Test
  void validAccountIsSaved() {
    when(accounts.saveAndFlush(any(AccountEntity.class))).thenAnswer(call -> {
      AccountEntity saved = call.getArgument(0);
      saved.setId(7);
      return saved;
    });

    server.createAccount(request("anna@example.test"), observer);

    var captor = ArgumentCaptor.forClass(AccountEntity.class);
    verify(accounts).saveAndFlush(captor.capture());
    assertEquals("anna@example.test", captor.getValue().getEmail());
    assertEquals("TENANT", captor.getValue().getRole());

    var reply = ArgumentCaptor.forClass(Account.class);
    verify(observer).onNext(reply.capture());
    assertEquals(7, reply.getValue().getId());
    verify(observer).onCompleted();
    verify(observer, never()).onError(any());
  }

  @Test
  void duplicateEmailIsRejected() {
    when(accounts.saveAndFlush(any(AccountEntity.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

    server.createAccount(request("anna@example.test"), observer);

    var error = ArgumentCaptor.forClass(Throwable.class);
    verify(observer).onError(error.capture());
    assertEquals(Status.Code.ALREADY_EXISTS, ((StatusRuntimeException) error.getValue()).getStatus().getCode());
    verify(observer, never()).onNext(any());
    verify(observer, never()).onCompleted();
  }
}
