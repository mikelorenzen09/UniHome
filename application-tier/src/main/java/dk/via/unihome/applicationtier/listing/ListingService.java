package dk.via.unihome.applicationtier.listing;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ListingService {

    // Throws InvalidListingException (ALT*1), NotALandlordException (ALT*2) or SaveNotConfirmedException (ALT*3)
    ListingDto createListing(int landlordId, CreateListingDto dto);

    List<ListingDto> getListings();

    // One page of published listings, newest first. Out-of-range values are adjusted (page >= 1, size 1-50).
    // A city ("" for all) keeps only listings whose city contains that text, ignoring letter case.
    // maxPrice (DKK, 0 for any) is the monthly total, rent + utilities. moveIn (null for any) is a day the home
    // must be free to live in.
    ListingPageDto getListingsPage(int page, int pageSize, String city, int maxPrice, LocalDate moveIn);

    // The cities that have published listings, sorted, each once (for search suggestions)
    List<String> getCities();

    Optional<ListingDto> getListing(int id);

    boolean saveListing(int tenantId, int listingId);

    void unsaveListing(int tenantId, int listingId);

    List<ListingDto> getSavedListings(int tenantId);

    // The listings the landlord has posted. Throws NotALandlordException
    List<ListingDto> getLandlordListings(int landlordId);

    Optional<Integer> addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main);

    Optional<ListingImageDto> getImage(int listingId, int imageId);

    boolean deleteImage(int landlordId, int listingId, int imageId);

    ListingDto updateListing(int landlordId, int listingId, CreateListingDto dto);

    void deleteListing(int landlordId, int listingId);
}
