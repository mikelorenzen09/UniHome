package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import dk.via.unihome.applicationtier.listing.ErrorResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * A tenant's leases, payments and cancellation. The user comes from the X-User-Id header.
 * Errors: 400 payment or cancel not allowed, 403 not your lease, 404 lease not found,
 * 409 conflict, 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/my-leases")
@RequiredArgsConstructor
public class MyLeaseController {

    private final LeaseService leaseService;

    @GetMapping
    public ResponseEntity<?> getMyLeases(@CurrentUser int userId) {
        try {
            return ResponseEntity.ok(leaseService.getTenantLeases(userId));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/{leaseId}/payments")
    public ResponseEntity<?> getPayments(@CurrentUser int userId, @PathVariable int leaseId) {
        try {
            return ResponseEntity.ok(leaseService.getPayments(userId, leaseId));
        } catch (LeaseNotFoundException e) {
            return notFound();
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PostMapping("/{leaseId}/payments")
    public ResponseEntity<?> payNextMonth(@CurrentUser int userId, @PathVariable int leaseId,
                                          @RequestBody PayRequestDto request) {
        if (!request.confirmed())
            return error(HttpStatus.BAD_REQUEST, "You have to confirm the payment.");
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(leaseService.payNextMonth(userId, leaseId));
        } catch (LeaseNotFoundException e) {
            return notFound();
        } catch (PaymentException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/{leaseId}/cancellation")
    public ResponseEntity<?> previewCancel(@CurrentUser int userId, @PathVariable int leaseId) {
        try {
            return ResponseEntity.ok(leaseService.previewCancel(userId, leaseId));
        } catch (LeaseNotFoundException e) {
            return notFound();
        } catch (NotYourLeaseException e) {
            return error(HttpStatus.FORBIDDEN, "This is not your lease.");
        } catch (CancelLeaseException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PostMapping("/{leaseId}/cancellation")
    public ResponseEntity<?> cancel(@CurrentUser int userId, @PathVariable int leaseId) {
        try {
            return ResponseEntity.ok(leaseService.cancel(userId, leaseId));
        } catch (LeaseNotFoundException e) {
            return notFound();
        } catch (NotYourLeaseException e) {
            return error(HttpStatus.FORBIDDEN, "This is not your lease.");
        } catch (CancelLeaseException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    private static ResponseEntity<ErrorResponseDto> notFound() {
        return error(HttpStatus.NOT_FOUND, "This lease was not found.");
    }

    private static ResponseEntity<ErrorResponseDto> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponseDto(message, List.of()));
    }

    private static ResponseEntity<ErrorResponseDto> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
    }
}
