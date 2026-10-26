package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.grpc.CreateListingRequest;
import dk.via.unihome.grpc.ListingServiceGrpc;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListingGrpcClient {

    private final ListingServiceGrpc.ListingServiceBlockingStub stub;

    public ListingDto createListing(CreateListingDto dto) {
        CreateListingRequest request = CreateListingRequest.newBuilder()
                .setName(dto.getName())
                .setDescription(dto.getDescription())
                .build();

        var listing = stub.createListing(request);

        return new ListingDto(
                listing.getId(),
                listing.getName(),
                listing.getDescription()
        );
    }
}