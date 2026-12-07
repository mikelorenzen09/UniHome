package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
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

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    // the landlord is the signed-in user (X-User-Id header), never a value from the JSON body
    @PostMapping
    public ResponseEntity<?> createListing(@CurrentUser int userId, @RequestBody CreateListingDto request) {
        try {
            ListingDto created = listingService.createListing(userId, request);

            // build location URI for the new listing, e.g. /api/listings/8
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
        }
    }

    @GetMapping
    public List<ListingDto> getListings() {
        return listingService.getListings();
    }

    // e.g. /api/listings/page?page=2&size=12&city=aarhus&maxPrice=5000&moveIn=2027-02-01
    // (pages start at 1; city, maxPrice and moveIn are optional)
    @GetMapping("/page")
    public ListingPageDto getListingsPage(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "12") int size,
                                          @RequestParam(defaultValue = "") String city,
                                          @RequestParam(defaultValue = "0") int maxPrice,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate moveIn) {
        return listingService.getListingsPage(page, size, city, maxPrice, moveIn);
    }

    // the cities with published listings, for search suggestions
    @GetMapping("/cities")
    public List<String> getCities() {
        return listingService.getCities();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingDto> getListing(@PathVariable int id) {
        return listingService.getListing(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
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
        }
    }

    @GetMapping("/{listingId}/images/{imageId}")
    public ResponseEntity<byte[]> getImage(@PathVariable int listingId, @PathVariable int imageId) {
        return listingService.getImage(listingId, imageId)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(image.contentType()))
                        .body(image.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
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
        }
    }
}
