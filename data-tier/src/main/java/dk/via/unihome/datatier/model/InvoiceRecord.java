package dk.via.unihome.datatier.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record InvoiceRecord(int id, int leaseId, LocalDate periodStart, LocalDate periodEnd, LocalDate dueDate,
                            long rentOre, long utilitiesOre, long depositOre, OffsetDateTime paidAt) {
}
