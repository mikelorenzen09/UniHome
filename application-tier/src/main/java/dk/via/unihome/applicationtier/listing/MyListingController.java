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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * A landlord's own listings: list, edit and delete. The user comes from the X-User-Id header.
 * Errors: 400 invalid listing, 403 not a landlord, 404 not found, 409 listing is rented,
 * 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/my-listings")
@RequiredArgsConstructor
public class MyListingController {

    private final ListingService listingService;

    @GetMapping
    public ResponseEntity<?> getMyListings(@CurrentUser int userId) {
        try {
            return ResponseEntity.ok(listingService.getLandlordListings(userId));
        } catch (NotALandlordException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ErrorResponseDto("Only landlords have posted listings.", List.of()));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PutMapping("/{listingId}")
    public ResponseEntity<?> updateListing(@CurrentUser int userId, @PathVariable int listingId,
                                           @RequestBody CreateListingDto request) {
        try {
            return ResponseEntity.ok(listingService.updateListing(userId, listingId, request));
        } catch (InvalidListingException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponseDto("Some details must be corrected.", e.getErrors()));
        } catch (NotALandlordException e) {
            return notALandlord();
        } catch (ListingNotFoundException e) {
            return notFound();
        } catch (SaveNotConfirmedException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ErrorResponseDto("The changes could not be confirmed as saved.", List.of()));
        }
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<?> deleteListing(@CurrentUser int userId, @PathVariable int listingId) {
        try {
            listingService.deleteListing(userId, listingId);
            return ResponseEntity.noContent().build();
        } catch (NotALandlordException e) {
            return notALandlord();
        } catch (ListingNotFoundException e) {
            return notFound();
        } catch (ListingRentedException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorResponseDto(e.getMessage(), List.of()));
        } catch (SaveNotConfirmedException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ErrorResponseDto("The listing could not be confirmed as deleted.", List.of()));
        }
    }

    private static ResponseEntity<ErrorResponseDto> notALandlord() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponseDto("Only landlords can change listings.", List.of()));
    }

    private static ResponseEntity<ErrorResponseDto> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponseDto("This listing no longer exists, or it isn't yours.", List.of()));
    }

    private static ResponseEntity<ErrorResponseDto> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
    }
}
