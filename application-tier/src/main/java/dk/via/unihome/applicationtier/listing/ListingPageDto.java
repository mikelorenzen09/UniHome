package dk.via.unihome.applicationtier.listing;

import java.util.List;

// JSON for one page of listings. Pages start at 1.
public record ListingPageDto(List<ListingDto> listings, int page, int pageSize, long totalCount, int totalPages) {
}
