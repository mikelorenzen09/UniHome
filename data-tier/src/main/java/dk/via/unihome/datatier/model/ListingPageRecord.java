package dk.via.unihome.datatier.model;

import java.util.List;

public record ListingPageRecord(List<ListingRecord> listings, int page, int pageSize, long totalCount,
                                int totalPages) {
}
