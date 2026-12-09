package dk.via.unihome.datatier.model;

import java.util.List;

public record LeaseCancelledRecord(LeaseCancellationRecord cancellation, int listingId,
                                   List<Integer> notifiedTenantIds) {}
