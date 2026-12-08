package dk.via.unihome.applicationtier.listing;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ListingService {

    ListingDto createListing(int landlordId, CreateListingDto dto);

    List<ListingDto> getListings();

    ListingPageDto getListingsPage(int page, int pageSize, String city, int maxPrice, LocalDate moveIn);

    List<String> getCities();

    Optional<ListingDto> getListing(int id);

    boolean saveListing(int tenantId, int listingId);

    void unsaveListing(int tenantId, int listingId);

    List<ListingDto> getSavedListings(int tenantId);

    List<ListingDto> getLandlordListings(int landlordId);

    Optional<Integer> addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main);

    Optional<ListingImageDto> getImage(int listingId, int imageId);

    boolean deleteImage(int landlordId, int listingId, int imageId);

    ListingDto updateListing(int landlordId, int listingId, CreateListingDto dto);

    void deleteListing(int landlordId, int listingId);
}
