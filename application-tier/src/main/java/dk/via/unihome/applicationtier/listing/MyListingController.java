package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// The listings the signed-in landlord has posted. The landlord comes from the X-User-Id header (@CurrentUser).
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
        }
    }
}
