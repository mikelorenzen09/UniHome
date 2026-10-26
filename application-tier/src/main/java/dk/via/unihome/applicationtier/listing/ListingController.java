package dk.via.unihome.applicationtier.listing;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @GetMapping
    public List<ListingDto> getListings() {
        return listingService.getListings();
    }

    @PostMapping
    public ResponseEntity<ListingDto> createListing(
            @RequestBody CreateListingDto request
    ) {
        if (request.getName() == null || request.getName().isBlank()
                || request.getDescription() == null || request.getDescription().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "name and description are required"
            );
        }

        ListingDto created = listingService.createListing(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}