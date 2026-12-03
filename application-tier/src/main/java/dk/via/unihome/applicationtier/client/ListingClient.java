package dk.via.unihome.applicationtier.client;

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
  public GetListingsPageResponse getListingsPage(int page, int pageSize)
  {
    GetListingsPageRequest request = GetListingsPageRequest.newBuilder().setPage(page).setPageSize(pageSize).build();
    return withTimeout().getListingsPage(request);
  }

  // Throws StatusRuntimeException: PERMISSION_DENIED if the account isn't a landlord
  public List<Listing> getLandlordListings(int landlordId)
  {
    GetLandlordListingsRequest request = GetLandlordListingsRequest.newBuilder().setLandlordId(landlordId).build();
    return withTimeout().getLandlordListings(request).getListingsList();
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
}
