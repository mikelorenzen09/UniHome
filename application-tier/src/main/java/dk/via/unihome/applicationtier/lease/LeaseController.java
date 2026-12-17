package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import dk.via.unihome.applicationtier.listing.ErrorResponseDto;
import dk.via.unihome.applicationtier.listing.ListingNotFoundException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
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
 * Rent options for a listing and renting an apartment. The user comes from the X-User-Id header.
 * Errors: 400 cannot rent, 403 not a tenant, 404 listing not found, 409 already rented,
 * 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/listings/{listingId}")
@RequiredArgsConstructor
public class LeaseController {

    private final LeaseService leaseService;

    @GetMapping("/rent-options")
    public ResponseEntity<?> getRentOptions(@PathVariable int listingId) {
        try {
            return ResponseEntity.ok(leaseService.getRentOptions(listingId));
        } catch (ListingNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PostMapping("/leases")
    public ResponseEntity<?> rent(@CurrentUser int userId, @PathVariable int listingId,
                                  @RequestBody RentRequestDto request) {
        if (!request.contractAccepted())
            return error(HttpStatus.BAD_REQUEST, "You have to accept the contract before paying.");
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(leaseService.rent(userId, listingId, request));
        } catch (NotATenantException e) {
            return error(HttpStatus.FORBIDDEN, "Only tenants can rent.");
        } catch (ListingNotFoundException e) {
            return error(HttpStatus.NOT_FOUND, "This listing is not available anymore.");
        } catch (RentException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    private static ResponseEntity<ErrorResponseDto> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponseDto(message, List.of()));
    }

    private static ResponseEntity<ErrorResponseDto> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
    }
}
