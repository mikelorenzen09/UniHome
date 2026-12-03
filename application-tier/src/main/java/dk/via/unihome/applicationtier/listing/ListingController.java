package dk.via.unihome.applicationtier.listing;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    public ResponseEntity<?> createListing(@RequestBody CreateListingDto request) {
        try {
            ListingDto created = listingService.createListing(request);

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

    // e.g. /api/listings/page?page=2&size=12 (pages start at 1)
    @GetMapping("/page")
    public ListingPageDto getListingsPage(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "12") int size) {
        return listingService.getListingsPage(page, size);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingDto> getListing(@PathVariable int id) {
        return listingService.getListing(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
