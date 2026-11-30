package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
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

// The signed-in tenant's saved listings. Used the chat.user package here since it helps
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
        }
    }

    @PutMapping("/{listingId}")
    public ResponseEntity<?> saveListing(@CurrentUser int userId, @PathVariable int listingId) {
        try {
            return listingService.saveListing(userId, listingId)
                    ? ResponseEntity.noContent().build() // lisitng saved
                    : ResponseEntity.notFound().build(); // listing not found
        } catch (NotATenantException e) {
            return notATenant();
        }
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<Void> unsaveListing(@CurrentUser int userId, @PathVariable int listingId) {
        listingService.unsaveListing(userId, listingId);
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<ErrorResponseDto> notATenant() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponseDto("Only tenants can save listings.", List.of()));
    }
}
