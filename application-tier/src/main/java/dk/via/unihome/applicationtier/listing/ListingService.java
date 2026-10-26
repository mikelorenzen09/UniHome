package dk.via.unihome.applicationtier.listing;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingGrpcClient grpcClient;

    public ListingDto createListing(CreateListingDto dto) {
        return grpcClient.createListing(dto);
    }
}