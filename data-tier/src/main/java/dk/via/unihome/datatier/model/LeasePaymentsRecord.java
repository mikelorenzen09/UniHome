package dk.via.unihome.datatier.model;

import java.util.List;

public record LeasePaymentsRecord(List<InvoiceRecord> invoices, InvoiceRecord nextPayment,
                                  boolean nextPaymentPayable) {
}
