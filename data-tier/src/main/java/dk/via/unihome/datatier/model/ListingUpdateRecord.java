package dk.via.unihome.datatier.model;

import java.util.List;

public record ListingUpdateRecord(ListingRecord listing, List<Integer> notifiedTenantIds) {}
