package dk.via.unihome.applicationtier.listing;

import java.util.List;
import java.util.Optional;

public interface ListingService {

    // Throws InvalidListingException (ALT*1), NotALandlordException (ALT*2) or SaveNotConfirmedException (ALT*3)
    ListingDto createListing(CreateListingDto dto);

    List<ListingDto> getListings();

    Optional<ListingDto> getListing(int id);
}
