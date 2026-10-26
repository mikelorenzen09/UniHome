package dk.via.unihome.applicationtier.client;

import dk.via.unihome.grpc.*;
import org.springframework.stereotype.Service;

import java.util.List;

// Wraps the generated stub, so the REST layer doesn't have to build request messages.
@Service
public class ListingClient
{

  private final ListingServiceGrpc.ListingServiceBlockingStub stub;

  public ListingClient(ListingServiceGrpc.ListingServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  public Listing createListing(String name, String description)
  {
    CreateListingRequest request = CreateListingRequest.newBuilder()
        .setName(name).setDescription(description).build();
    return stub.createListing(request);
  }

  public List<Listing> getListings()
  {
    GetListingsRequest request = GetListingsRequest.newBuilder().build();
    GetListingsResponse response = stub.getListings(request);
    return response.getListingsList();
  }

  public Listing getListing(String id)
  {
    GetListingRequest request = GetListingRequest.newBuilder().setId(id)
        .build();
    return stub.getListing(request);
  }
}
