package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.listing.ListingNotFoundException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
import dk.via.unihome.generated.Invoice;
import dk.via.unihome.generated.Lease;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaseService {

    private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");

    private final LeaseClient leaseClient;

    public List<RentOptionDto> getRentOptions(int listingId) {
        try {
            return leaseClient.getRentOptions(listingId).stream()
                    .map(option -> new RentOptionDto(option.getUnitId(), option.getPeriodId(),
                            option.getApartmentNumbersList()))
                    .toList();
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case NOT_FOUND -> throw new ListingNotFoundException();
                default -> throw e;
            }
        }
    }

    public LeaseDto rent(int tenantId, int listingId, RentRequestDto request) {
        var number = request.apartmentNumber() == null ? "" : request.apartmentNumber().strip();
        try {
            return toDto(leaseClient.rent(tenantId, listingId, request.periodId(), number));
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case PERMISSION_DENIED -> throw new NotATenantException();
                case NOT_FOUND -> throw new ListingNotFoundException();
                case FAILED_PRECONDITION -> throw new RentException(e.getStatus().getDescription());
                default -> throw e;
            }
        }
    }

    public List<LeaseDto> getTenantLeases(int tenantId) {
        return leaseClient.getTenantLeases(tenantId).stream().map(LeaseService::toDto).toList();
    }

    public LeasePaymentsDto getPayments(int tenantId, int leaseId) {
        try {
            var payments = leaseClient.getPayments(tenantId, leaseId);
            var next = payments.hasNextPayment()
                    ? toDto(payments.getNextPayment(), payments.getNextPaymentPayable())
                    : null;
            return new LeasePaymentsDto(payments.getInvoicesList().stream().map(i -> toDto(i, false)).toList(), next);
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case NOT_FOUND -> throw new LeaseNotFoundException();
                default -> throw e;
            }
        }
    }

    public PaymentDto payNextMonth(int tenantId, int leaseId) {
        try {
            return toDto(leaseClient.payNextMonth(tenantId, leaseId), false);
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case NOT_FOUND -> throw new LeaseNotFoundException();
                case FAILED_PRECONDITION -> throw new PaymentException(e.getStatus().getDescription());
                default -> throw e;
            }
        }
    }

    // payable: the month can be paid now (only known for the next payment)
    private static PaymentDto toDto(Invoice invoice, boolean payable) {
        var rent = toDkk(invoice.getRentOre());
        var utilities = toDkk(invoice.getUtilitiesOre());
        var deposit = toDkk(invoice.getDepositOre());
        var today = LocalDate.now(DENMARK);
        String status;
        if (!invoice.getPaidAt().isEmpty()) status = "PAID";
        else if (LocalDate.parse(invoice.getDueDate()).isBefore(today)) status = "OVERDUE";
        else if (payable) status = "DUE";
        else status = "NOT_DUE_YET";
        return new PaymentDto(invoice.getId(), invoice.getPeriodStart(), invoice.getPeriodEnd(),
                invoice.getDueDate(), rent, utilities, deposit, rent.add(utilities).add(deposit), status,
                invoice.getPaidAt());
    }

    private static LeaseDto toDto(Lease lease) {
        var rent = toDkk(lease.getMonthlyRentOre());
        var utilities = toDkk(lease.getFixedUtilitiesOre());
        var deposit = toDkk(lease.getDepositOre());
        return new LeaseDto(lease.getId(), lease.getPeriodId(), lease.getApartmentNumber(), lease.getStartDate(),
                lease.getEndDate(), rent, utilities, rent.add(utilities), deposit,
                deposit.add(rent).add(utilities), lease.getContractText());
    }

    // øre -> DKK: 350050 -> 3500.50
    private static BigDecimal toDkk(long ore) {
        return BigDecimal.valueOf(ore, 2);
    }
}