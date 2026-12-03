package dk.via.unihome.applicationtier.listing;

import java.util.List;
import java.util.Optional;

public interface ListingService {

    // Throws InvalidListingException (ALT*1), NotALandlordException (ALT*2) or SaveNotConfirmedException (ALT*3)
    ListingDto createListing(CreateListingDto dto);

    List<ListingDto> getListings();

    // One page of published listings, newest first. Out-of-range values are adjusted (page >= 1, size 1-50).
    ListingPageDto getListingsPage(int page, int pageSize);

    Optional<ListingDto> getListing(int id);

    boolean saveListing(int tenantId, int listingId);

    void unsaveListing(int tenantId, int listingId);

    List<ListingDto> getSavedListings(int tenantId);

    // The listings the landlord has posted. Throws NotALandlordException
    List<ListingDto> getLandlordListings(int landlordId);
}
