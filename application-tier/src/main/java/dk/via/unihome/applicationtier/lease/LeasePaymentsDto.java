package dk.via.unihome.applicationtier.lease;

import java.util.List;

// nextPayment is null when every month of the lease is paid
public record LeasePaymentsDto(List<PaymentDto> payments, PaymentDto nextPayment) {
}
