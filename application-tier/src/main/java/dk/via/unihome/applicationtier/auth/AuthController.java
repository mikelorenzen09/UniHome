package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountServiceGrpc.AccountServiceBlockingStub accounts;
    public AuthController(GrpcChannelFactory channels) {
        accounts = AccountServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
    }
    public record RegisterRequest(String email, String password, String firstName, String lastName, String phone, String role, boolean studentStatus) {}
    public record LoginRequest(String email, String password) {}
    public record UserInfo(int id, String email, String firstName, String lastName, String role) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserInfo register(@RequestBody RegisterRequest request) {
        if (request.email() == null || !request.email().trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
            || request.password() == null || request.password().isBlank() || request.password().length() > 255
            || request.firstName() == null || request.firstName().isBlank() || request.firstName().length() > 255
            || request.lastName() == null || request.lastName().isBlank() || request.lastName().length() > 255
            || request.email().trim().length() > 255 || (request.phone() != null && request.phone().length() > 40)
            || !("TENANT".equals(request.role()) || "LANDLORD".equals(request.role()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please check your details");
        }
        if ("TENANT".equals(request.role()) && !request.studentStatus())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only students can register as tenants");
        var entry = CreateAccountRequest.newBuilder().setEmail(request.email().trim().toLowerCase(Locale.ROOT))
            .setPassword(request.password()).setFirstName(request.firstName().trim()).setLastName(request.lastName().trim())
            .setPhone(request.phone() == null ? "" : request.phone().trim()).setRole(request.role()).build();
        try { return info(accounts.createAccount(entry)); }
        catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.ALREADY_EXISTS)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
            throw e;
        }
    }

    @PostMapping("/login")
    public UserInfo login(@RequestBody LoginRequest request) {
        if (request.email() == null || request.password() == null) throw invalidLogin();
        try {
            Account account = accounts.findAccount(FindAccountRequest.newBuilder().setEmail(request.email().trim()).build());
            // The example accounts are placeholders, not real login credentials.
            if (account.getPassword().equals("!NO_LOGIN!") || !account.getPassword().equals(request.password())) throw invalidLogin();
            return info(account);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) throw invalidLogin();
            throw e;
        }
    }
    private static ResponseStatusException invalidLogin() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"); }
    private static UserInfo info(Account account) { return new UserInfo(account.getId(), account.getEmail(), account.getFirstName(), account.getLastName(), account.getRole()); }
}
