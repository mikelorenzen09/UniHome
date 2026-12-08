package dk.via.unihome.applicationtier.lease;

import java.math.BigDecimal;

public record LeaseCancellationDto(int leaseId, boolean beforeStart, String endDate,
                                   BigDecimal deposit, BigDecimal unpaid, BigDecimal refund) {
}
