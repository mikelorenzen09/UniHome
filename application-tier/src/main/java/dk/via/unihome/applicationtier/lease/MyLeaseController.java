package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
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

// The signed-in tenant's leases and their monthly payments (FR10).
// The tenant comes from the X-User-Id header (@CurrentUser)
@RestController
@RequestMapping("/api/my-leases")
@RequiredArgsConstructor
public class MyLeaseController {

    private final LeaseService leaseService;

    @GetMapping
    public List<LeaseDto> getMyLeases(@CurrentUser int userId) {
        return leaseService.getTenantLeases(userId);
    }

    @GetMapping("/{leaseId}/payments")
    public ResponseEntity<?> getPayments(@CurrentUser int userId, @PathVariable int leaseId) {
        try {
            return ResponseEntity.ok(leaseService.getPayments(userId, leaseId));
        } catch (LeaseNotFoundException e) {
            return notFound();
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
        }
    }

    private static ResponseEntity<ErrorResponseDto> notFound() {
        return error(HttpStatus.NOT_FOUND, "This lease was not found.");
    }

    private static ResponseEntity<ErrorResponseDto> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponseDto(message, List.of()));
    }
}
