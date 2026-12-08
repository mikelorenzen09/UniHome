package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

public record PaymentDto(int id, String periodStart, String periodEnd, String dueDate, BigDecimal rent,
                         BigDecimal utilities, BigDecimal deposit, BigDecimal total, String status,
                         String paidAt) {
}
