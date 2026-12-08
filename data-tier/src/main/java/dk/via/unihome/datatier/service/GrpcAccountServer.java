package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountRecord;
import dk.via.unihome.generated.Account;
import dk.via.unihome.generated.AccountServiceGrpc;
import dk.via.unihome.generated.CreateAccountRequest;
import dk.via.unihome.generated.FindAccountRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class GrpcAccountServer extends AccountServiceGrpc.AccountServiceImplBase {
  private static final Logger LOG = LoggerFactory.getLogger(GrpcAccountServer.class);

  private final AccountService accountService;

  public GrpcAccountServer(AccountService accountService) {
    this.accountService = accountService;
  }

  @Override
  public void createAccount(CreateAccountRequest request, StreamObserver<Account> responseObserver) {
    AccountRecord account;
    try {
      account = accountService.createAccount(request.getEmail(), request.getPassword(),
          request.getFirstName(), request.getLastName(), request.getPhone(), request.getRole());
    } catch (EmailTakenException e) {
      responseObserver.onError(Status.ALREADY_EXISTS.withDescription("Email already registered").asRuntimeException());
      return;
    }
    responseObserver.onNext(AccountMapper.toProto(account));
    LOG.info("Account [{}] created as {}", account.id(), account.role());
    responseObserver.onCompleted();
  }

  @Override
  public void findAccount(FindAccountRequest request, StreamObserver<Account> responseObserver) {
    var account = accountService.findAccount(request.getEmail());
    if (account.isEmpty()) {
      responseObserver.onError(Status.NOT_FOUND.asRuntimeException());
      return;
    }
    responseObserver.onNext(AccountMapper.toProto(account.get()));
    LOG.info("Account [{}] retrieved", account.get().id());
    responseObserver.onCompleted();
  }

  private static class AccountMapper {
    static Account toProto(AccountRecord account) {
      return Account.newBuilder()
          .setId(account.id())
          .setEmail(account.email())
          .setPassword(account.password())
          .setFirstName(account.firstName())
          .setLastName(account.lastName())
          .setPhone(account.phone() == null ? "" : account.phone())
          .setRole(account.role())
          .build();
    }
  }
}
