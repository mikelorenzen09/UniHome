package dk.via.unihome.datatier.model;

import java.util.List;

// nextPayment is null when every month of the lease is paid
public record LeasePaymentsRecord(List<InvoiceRecord> invoices, InvoiceRecord nextPayment,
                                  boolean nextPaymentPayable) {
}
