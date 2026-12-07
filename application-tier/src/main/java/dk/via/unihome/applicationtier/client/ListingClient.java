package dk.via.unihome.applicationtier.client;

import com.google.protobuf.ByteString;
import dk.via.unihome.generated.*;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

// Wraps the generated stub, so the REST layer doesn't have to build request messages.
@Service
public class ListingClient
{
  // A stuck data tier fails with DEADLINE_EXCEEDED instead of hanging the request
  private static final long TIMEOUT_SECONDS = 5;

  private final ListingServiceGrpc.ListingServiceBlockingStub stub;

  public ListingClient(ListingServiceGrpc.ListingServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  private ListingServiceGrpc.ListingServiceBlockingStub withTimeout()
  {
    return stub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  // Throws StatusRuntimeException: PERMISSION_DENIED if the account isn't a landlord
  public Listing createListing(int landlordId, Listing listing)
  {
    CreateListingRequest request = CreateListingRequest.newBuilder()
        .setLandlordId(landlordId).setListing(listing).build();
    return withTimeout().createListing(request);
  }

  public List<Listing> getListings()
  {
    GetListingsRequest request = GetListingsRequest.newBuilder().build();
    GetListingsResponse response = withTimeout().getListings(request);
    return response.getListingsList();
  }

  // Throws StatusRuntimeException: PERMISSION_DENIED if the account isn't a tenant, NOT_FOUND for an unknown listing
  public void saveListing(int tenantId, int listingId)
  {
    SavedListingRequest request = SavedListingRequest.newBuilder()
        .setTenantId(tenantId).setListingId(listingId).build();
    withTimeout().saveListing(request);
  }

  public void unsaveListing(int tenantId, int listingId)
  {
    SavedListingRequest request = SavedListingRequest.newBuilder()
        .setTenantId(tenantId).setListingId(listingId).build();
    withTimeout().unsaveListing(request);
  }

  // Throws StatusRuntimeException: PERMISSION_DENIED if the account isn't a tenant
  public List<Listing> getSavedListings(int tenantId)
  {
    GetSavedListingsRequest request = GetSavedListingsRequest.newBuilder().setTenantId(tenantId).build();
    return withTimeout().getSavedListings(request).getListingsList();
  }

  // One page of published listings, newest first. Pages start at 1.
  // city "" means all cities
  public GetListingsPageResponse getListingsPage(int page, int pageSize, String city, long maxPriceOre, String moveInDate)
  {
    GetListingsPageRequest request = GetListingsPageRequest.newBuilder()
        .setPage(page).setPageSize(pageSize).setCity(city)
        .setMaxPriceOre(maxPriceOre).setMoveInDate(moveInDate).build();
    return withTimeout().getListingsPage(request);
  }

  // The cities that have published listings, sorted
  public List<String> getCities()
  {
    return withTimeout().getCities(GetCitiesRequest.newBuilder().build()).getCitiesList();
  }

  // Throws StatusRuntimeException: PERMISSION_DENIED if the account isn't a landlord
  public List<Listing> getLandlordListings(int landlordId)
  {
    GetLandlordListingsRequest request = GetLandlordListingsRequest.newBuilder().setLandlordId(landlordId).build();
    return withTimeout().getLandlordListings(request).getListingsList();
  }

  // the changed listing, and the tenants who were told it is available again
  public UpdateListingResponse updateListing(int landlordId, Listing listing)
  {
    UpdateListingRequest request = UpdateListingRequest.newBuilder()
        .setLandlordId(landlordId).setListing(listing).build();
    return withTimeout().updateListing(request);
  }

  // deletes the listing from the database
  public void deleteListing(int landlordId, int listingId)
  {
    DeleteListingRequest request = DeleteListingRequest.newBuilder()
        .setLandlordId(landlordId).setListingId(listingId).build();
    withTimeout().deleteListing(request);
  }

  public Optional<Listing> getListing(int id)
  {
    GetListingRequest request = GetListingRequest.newBuilder().setId(id)
        .build();
    try {
      return Optional.of(withTimeout().getListing(request));
    } catch (StatusRuntimeException exception) {
      if (exception.getStatus().getCode() == Status.Code.NOT_FOUND) {
        return Optional.empty();
      }
      throw exception;
    }
  }

  public ListingImage addListingImage(int landlordId, int listingId, String contentType, byte[] data, boolean main)
  {
    AddListingImageRequest request = AddListingImageRequest.newBuilder()
        .setLandlordId(landlordId).setListingId(listingId).setContentType(contentType)
        .setData(ByteString.copyFrom(data)).setIsMain(main).build();
    return withTimeout().addListingImage(request);
  }

  public Optional<ListingImage> getListingImage(int listingId, int imageId)
  {
    GetListingImageRequest request = GetListingImageRequest.newBuilder()
        .setListingId(listingId).setImageId(imageId).build();
    try {
      return Optional.of(withTimeout().getListingImage(request));
    } catch (StatusRuntimeException exception) {
      if (exception.getStatus().getCode() == Status.Code.NOT_FOUND) {
        return Optional.empty();
      }
      throw exception;
    }
  }

  public void deleteListingImage(int landlordId, int listingId, int imageId)
  {
    DeleteListingImageRequest request = DeleteListingImageRequest.newBuilder()
        .setLandlordId(landlordId).setListingId(listingId).setImageId(imageId).build();
    withTimeout().deleteListingImage(request);
  }
}
