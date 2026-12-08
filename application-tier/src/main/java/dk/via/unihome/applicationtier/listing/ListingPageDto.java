package dk.via.unihome.applicationtier.listing;

import java.util.List;

public record ListingPageDto(List<ListingDto> listings, int page, int pageSize, long totalCount, int totalPages) {
}
