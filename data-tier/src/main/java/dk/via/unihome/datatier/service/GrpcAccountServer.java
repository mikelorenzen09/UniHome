package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class GrpcAccountServer extends AccountServiceGrpc.AccountServiceImplBase {
    private final AccountService accountService;
    public GrpcAccountServer(AccountService accountService) { this.accountService = accountService; }

    @Override
    public void createAccount(CreateAccountRequest request, StreamObserver<Account> observer) {
        try {
            AccountEntity account = accountService.createAccount(request.getEmail(), request.getPassword(),
                request.getFirstName(), request.getLastName(), request.getPhone(), request.getRole());
            observer.onNext(toMessage(account));
            observer.onCompleted();
        } catch (EmailTakenException e) {
            observer.onError(Status.ALREADY_EXISTS.withDescription("Email already registered").asRuntimeException());
        }
    }

    @Override
    public void findAccount(FindAccountRequest request, StreamObserver<Account> observer) {
        var account = accountService.findAccount(request.getEmail());
        if (account.isEmpty()) {
            observer.onError(Status.NOT_FOUND.asRuntimeException());
            return;
        }
        observer.onNext(toMessage(account.get()));
        observer.onCompleted();
    }

    private Account toMessage(AccountEntity account) {
        return Account.newBuilder().setId(account.getId()).setEmail(account.getEmail())
            .setPassword(account.getPassword()).setFirstName(account.getFirstName())
            .setLastName(account.getLastName()).setPhone(account.getPhone() == null ? "" : account.getPhone())
            .setRole(account.getRole()).build();
    }
}