package dk.via.unihome.datatier.model;

import java.time.LocalDate;

// Amounts are in øre
public record LeaseCancellationRecord(int leaseId, boolean beforeStart, LocalDate endDate, long depositOre,
                                      long unpaidOre, long refundOre) {
}
