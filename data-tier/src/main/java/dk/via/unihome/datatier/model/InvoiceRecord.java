package dk.via.unihome.datatier.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;

// One month of a lease. Amounts are in øre; id is 0 and paidAt null while it is not paid
public record InvoiceRecord(int id, int leaseId, LocalDate periodStart, LocalDate periodEnd, LocalDate dueDate,
                            long rentOre, long utilitiesOre, long depositOre, OffsetDateTime paidAt) {
}
