package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class GrpcAccountServer extends AccountServiceGrpc.AccountServiceImplBase {
    private final AccountRepository accounts;
    public GrpcAccountServer(AccountRepository accounts) { this.accounts = accounts; }

    @Override
    public void createAccount(CreateAccountRequest request, StreamObserver<Account> observer) {
        try {
            AccountEntity account = new AccountEntity();
            account.setEmail(request.getEmail());
            account.setPassword(request.getPassword());
            account.setFirstName(request.getFirstName());
            account.setLastName(request.getLastName());
            account.setPhone(request.getPhone());
            account.setRole(request.getRole());
            observer.onNext(toMessage(accounts.saveAndFlush(account)));
            observer.onCompleted();
        } catch (DataIntegrityViolationException e) {
            observer.onError(Status.ALREADY_EXISTS.withDescription("Email already registered").asRuntimeException());
        }
    }

    @Override
    public void findAccount(FindAccountRequest request, StreamObserver<Account> observer) {
        var account = accounts.findByEmailIgnoreCase(request.getEmail());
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
