package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.listing.ErrorResponseDto;
import dk.via.unihome.applicationtier.listing.NotALandlordException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Who rents what in the signed-in landlord's listings. The landlord comes from the X-User-Id header (@CurrentUser)
@RestController
@RequestMapping("/api/my-listings/rented-apartments")
@RequiredArgsConstructor
public class RentedApartmentController {

    private final LeaseService leaseService;

    @GetMapping
    public ResponseEntity<?> getRentedApartments(@CurrentUser int userId) {
        try {
            return ResponseEntity.ok(leaseService.getRentedApartments(userId));
        } catch (NotALandlordException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ErrorResponseDto("Only landlords can see who rents their apartments.", List.of()));
        }
    }
}
