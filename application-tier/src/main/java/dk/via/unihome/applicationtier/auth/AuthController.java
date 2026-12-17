package dk.via.unihome.applicationtier.auth;

import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Register and log in. These are the only endpoints that do not need the X-User-Id header.
 * Errors: 400 invalid details, 401 wrong email or password, 409 email already used,
 * 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@RequestBody RegisterRequestDto request) {
        try {
            return authService.register(request);
        } catch (InvalidAccountException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (EmailTakenException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        } catch (DataTierUnavailableException e) {
            throw unavailable();
        }
    }

    @PostMapping("/login")
    public UserDto login(@RequestBody LoginRequestDto request) {
        try {
            return authService.login(request);
        } catch (InvalidLoginException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        } catch (DataTierUnavailableException e) {
            throw unavailable();
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "The service is not available right now. Try again later.");
    }
}
