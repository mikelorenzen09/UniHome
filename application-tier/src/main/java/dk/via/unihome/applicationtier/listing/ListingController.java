package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.client.DataTierUnavailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * Browsing and creating listings, and listing images. The user comes from the X-User-Id header.
 * Errors: 400 invalid listing, 403 not a landlord, 404 not found, 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    public ResponseEntity<?> createListing(@CurrentUser int userId, @RequestBody CreateListingDto request) {
        try {
            ListingDto created = listingService.createListing(userId, request);

            URI location = ServletUriComponentsBuilder
                    .fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(created.id())
                    .toUri();
            return ResponseEntity.created(location).body(created);
        } catch (InvalidListingException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponseDto("Some details must be corrected.", e.getErrors()));
        } catch (NotALandlordException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ErrorResponseDto("Only landlords can publish listings.", List.of()));
        } catch (SaveNotConfirmedException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ErrorResponseDto("The listing could not be confirmed as saved.", List.of()));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping
    public ResponseEntity<?> getListings() {
        try {
            return ResponseEntity.ok(listingService.getListings());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/page")
    public ResponseEntity<?> getListingsPage(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "12") int size,
                                             @RequestParam(defaultValue = "") String city,
                                             @RequestParam(defaultValue = "0") int maxPrice,
                                             @RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate moveIn) {
        try {
            return ResponseEntity.ok(listingService.getListingsPage(page, size, city, maxPrice, moveIn));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/cities")
    public ResponseEntity<?> getCities() {
        try {
            return ResponseEntity.ok(listingService.getCities());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getListing(@PathVariable int id) {
        try {
            var listing = listingService.getListing(id);
            if (listing.isEmpty()) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(listing.get());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @PostMapping("/{listingId}/images")
    public ResponseEntity<?> addImage(@CurrentUser int userId, @PathVariable int listingId,
                                      @RequestParam("file") MultipartFile file,
                                      @RequestParam(defaultValue = "false") boolean main) throws IOException {
        try {
            var imageId = listingService.addImage(userId, listingId, file.getContentType(), file.getBytes(), main);
            if (imageId.isEmpty()) return ResponseEntity.notFound().build();

            URI location = ServletUriComponentsBuilder
                    .fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(imageId.get())
                    .toUri();
            return ResponseEntity.created(location).build();
        } catch (InvalidListingException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponseDto("The image could not be uploaded.", e.getErrors()));
        } catch (NotALandlordException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ErrorResponseDto("Only the landlord of the listing can add images.", List.of()));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @GetMapping("/{listingId}/images/{imageId}")
    public ResponseEntity<?> getImage(@PathVariable int listingId, @PathVariable int imageId) {
        try {
            var image = listingService.getImage(listingId, imageId);
            if (image.isEmpty()) return ResponseEntity.notFound().build();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(image.get().contentType()))
                    .body(image.get().data());
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    @DeleteMapping("/{listingId}/images/{imageId}")
    public ResponseEntity<?> deleteImage(@CurrentUser int userId, @PathVariable int listingId,
                                         @PathVariable int imageId) {
        try {
            if (!listingService.deleteImage(userId, listingId, imageId)) return ResponseEntity.notFound().build();
            return ResponseEntity.noContent().build();
        } catch (NotALandlordException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ErrorResponseDto("Only the landlord of the listing can delete images.", List.of()));
        } catch (DataTierUnavailableException e) {
            return unavailable();
        }
    }

    private static ResponseEntity<ErrorResponseDto> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponseDto("The service is not available right now. Try again later.", List.of()));
    }
}
