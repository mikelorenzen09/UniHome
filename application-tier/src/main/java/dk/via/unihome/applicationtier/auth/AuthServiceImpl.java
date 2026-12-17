package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.applicationtier.client.AccountClient;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import dk.via.unihome.generated.Account;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Registration and login. A tenant must be a student. The phone number is optional, and the
 * email must look like an email. A password of !NO_LOGIN! marks an account that cannot log in.
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final AccountClient accountClient;

    public AuthServiceImpl(AccountClient accountClient) {
        this.accountClient = accountClient;
    }

    @Override
    public UserDto register(RegisterRequestDto request) {
        if (!isValid(request)) throw new InvalidAccountException("Please check your details");
        if ("TENANT".equals(request.role()) && !request.studentStatus())
            throw new InvalidAccountException("Only students can register as tenants");

        var email = request.email().trim().toLowerCase(Locale.ROOT);
        var phone = request.phone() == null ? "" : request.phone().trim();
        try {
            return toDto(accountClient.createAccount(email, request.password(), request.firstName().trim(),
                    request.lastName().trim(), phone, request.role()));
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.ALREADY_EXISTS) throw new EmailTakenException();
            throw dataTierError(e);
        }
    }

    @Override
    public UserDto login(LoginRequestDto request) {
        if (request.email() == null || request.password() == null) throw new InvalidLoginException();

        Account account;
        try {
            account = accountClient.findAccount(request.email().trim());
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) throw new InvalidLoginException();
            throw dataTierError(e);
        }
        if (account.getPassword().equals("!NO_LOGIN!") || !account.getPassword().equals(request.password()))
            throw new InvalidLoginException();
        return toDto(account);
    }

    private static boolean isValid(RegisterRequestDto request) {
        return request.email() != null
                && request.email().trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                && request.email().trim().length() <= 255
                && isFilled(request.password())
                && isFilled(request.firstName())
                && isFilled(request.lastName())
                && isValidPhone(request.phone())
                && ("TENANT".equals(request.role()) || "LANDLORD".equals(request.role()));
    }

    /** Accepts Danish numbers (8 digits, optional +45 or 0045) or an international +number. */
    private static boolean isValidPhone(String phone) {
        if (phone == null || phone.isBlank()) return true;
        var digits = phone.trim().replace(" ", "");
        return digits.matches("^(\\+45|0045)?[0-9]{8}$") || digits.matches("^\\+[0-9]{8,15}$");
    }

    private static boolean isFilled(String value) {
        return value != null && !value.isBlank() && value.length() <= 255;
    }

    private static UserDto toDto(Account account) {
        return new UserDto(account.getId(), account.getEmail(), account.getFirstName(), account.getLastName(),
                account.getRole());
    }

    private static RuntimeException dataTierError(StatusRuntimeException e) {
        return switch (e.getStatus().getCode()) {
            case UNAVAILABLE, DEADLINE_EXCEEDED -> new DataTierUnavailableException(e);
            default -> e;
        };
    }
}
