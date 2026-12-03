package dk.via.unihome.applicationtier.listing;

import java.util.List;
import java.util.Optional;

public interface ListingService {

    // Throws InvalidListingException (ALT*1), NotALandlordException (ALT*2) or SaveNotConfirmedException (ALT*3)
    ListingDto createListing(CreateListingDto dto);

    List<ListingDto> getListings();

    Optional<ListingDto> getListing(int id);

    boolean saveListing(int tenantId, int listingId);

    void unsaveListing(int tenantId, int listingId);

    List<ListingDto> getSavedListings(int tenantId);

    // The listings the landlord has posted. Throws NotALandlordException
    List<ListingDto> getLandlordListings(int landlordId);

    Optional<Integer> addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main);

    Optional<ListingImageDto> getImage(int listingId, int imageId);

    ListingDto updateListing(int landlordId, int listingId, CreateListingDto dto);

    void deleteListing(int landlordId, int listingId);
}
