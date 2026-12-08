package dk.via.unihome.applicationtier.lease;

import java.util.List;

public record LeasePaymentsDto(List<PaymentDto> payments, PaymentDto nextPayment) {
}
