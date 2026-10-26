package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.grpc.Listing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingClient listingClient;

    public ListingDto createListing(CreateListingDto dto) {
        var listing = listingClient.createListing(dto.getName(), dto.getDescription());
        return toDto(listing);
    }

    public List<ListingDto> getListings() {
        return listingClient.getListings().stream()
                .map(ListingService::toDto)
                .toList();
    }

    private static ListingDto toDto(Listing listing) {
        return new ListingDto(listing.getId(), listing.getName(), listing.getDescription());
    }
}
