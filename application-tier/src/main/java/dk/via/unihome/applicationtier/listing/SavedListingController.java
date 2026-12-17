package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The listings a tenant has saved. The user comes from the X-User-Id header.
 * Errors: 403 not a tenant, 404 listing not found, 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/saved-listings")
@RequiredArgsConstructor
public class SavedListingController {

    private final ListingService listingService;

    @GetMapping
    public ResponseEntity<?> getSavedListings(@CurrentUser int userId) {
        try {
            return ResponseEntity.ok(listingService.getSavedListings(userId));
        } catch (NotATenantException e) {
            return notATenant();
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PutMapping("/{listingId}")
    public ResponseEntity<?> saveListing(@CurrentUser int userId, @PathVariable int listingId) {
        try {
            return listingService.saveListing(userId, listingId)
                    ? ResponseEntity.noContent().build()
                    : ResponseEntity.notFound().build();
        } catch (NotATenantException e) {
            return notATenant();
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<?> unsaveListing(@CurrentUser int userId, @PathVariable int listingId) {
        try {
            listingService.unsaveListing(userId, listingId);
            return ResponseEntity.noContent().build();
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    private static ResponseEntity<ErrorResponseDto> notATenant() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponseDto("Only tenants can save listings.", List.of()));
    }

    private static ResponseEntity<ErrorResponseDto> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
    }
}
