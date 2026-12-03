package dk.via.unihome.datatier.model;

import java.util.List;

// One page of listings. Pages start at 1.
public record ListingPageRecord(List<ListingRecord> listings, int page, int pageSize, long totalCount,
                                int totalPages) {
}
