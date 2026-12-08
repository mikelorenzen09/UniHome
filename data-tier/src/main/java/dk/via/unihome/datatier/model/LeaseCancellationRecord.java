package dk.via.unihome.datatier.model;

import java.time.LocalDate;

public record LeaseCancellationRecord(int leaseId, boolean beforeStart, LocalDate endDate, long depositOre,
                                      long unpaidOre, long refundOre) {
}
