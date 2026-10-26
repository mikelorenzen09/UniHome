package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.client.ListingClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingClient listingClient;

    public ListingDto createListing(CreateListingDto dto) {
        var listing = listingClient.createListing(dto.getName(), dto.getDescription());
        return new ListingDto(listing.getId(), listing.getName(), listing.getDescription());
    }
}
