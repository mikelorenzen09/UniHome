package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.listing.ListingNotFoundException;
import dk.via.unihome.applicationtier.listing.NotALandlordException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
import dk.via.unihome.generated.Invoice;
import dk.via.unihome.generated.Lease;
import dk.via.unihome.generated.LeaseCancellation;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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

    public List<RentedApartmentDto> getRentedApartments(int landlordId) {
        try {
            return leaseClient.getRentedApartments(landlordId).stream()
                    .map(apartment -> new RentedApartmentDto(apartment.getPeriodId(), apartment.getApartmentNumber(),
                            apartment.getTenantName()))
                    .toList();
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case PERMISSION_DENIED -> throw new NotALandlordException();
                default -> throw e;
            }
        }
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

    public LeaseCancellationDto previewCancel(int tenantId, int leaseId) {
        try {
            return toDto(leaseClient.previewCancel(tenantId, leaseId));
        } catch (StatusRuntimeException e) {
            throw cancelError(e);
        }
    }

    public LeaseCancellationDto cancel(int tenantId, int leaseId) {
        try {
            return toDto(leaseClient.cancel(tenantId, leaseId));
        } catch (StatusRuntimeException e) {
            throw cancelError(e);
        }
    }

    private static RuntimeException cancelError(StatusRuntimeException e) {
        return switch (e.getStatus().getCode()) {
            case NOT_FOUND -> new LeaseNotFoundException();
            case PERMISSION_DENIED -> new NotYourLeaseException();
            case FAILED_PRECONDITION -> new CancelLeaseException(e.getStatus().getDescription());
            default -> e;
        };
    }

    // payable: the month can be paid now (only known for the next payment)
    private static PaymentDto toDto(Invoice invoice, boolean payable) {
        var today = LocalDate.now(DENMARK);
        String status;
        if (!invoice.getPaidAt().isEmpty()) status = "PAID";
        else if (LocalDate.parse(invoice.getDueDate()).isBefore(today)) status = "OVERDUE";
        else if (payable) status = "DUE";
        else status = "NOT_DUE_YET";
        long totalOre = invoice.getRentOre() + invoice.getUtilitiesOre() + invoice.getDepositOre();
        return new PaymentDto(invoice.getId(), invoice.getPeriodStart(), invoice.getPeriodEnd(),
                invoice.getDueDate(), toDkk(invoice.getRentOre()), toDkk(invoice.getUtilitiesOre()),
                toDkk(invoice.getDepositOre()), toDkk(totalOre), status, invoice.getPaidAt());
    }

    private static LeaseDto toDto(Lease lease) {
        long monthOre = lease.getMonthlyRentOre() + lease.getFixedUtilitiesOre();
        return new LeaseDto(lease.getId(), lease.getPeriodId(), lease.getApartmentNumber(), lease.getStartDate(),
                lease.getEndDate(), toDkk(lease.getMonthlyRentOre()), toDkk(lease.getFixedUtilitiesOre()),
                toDkk(monthOre), toDkk(lease.getDepositOre()), toDkk(monthOre + lease.getDepositOre()),
                lease.getContractText(), lease.getListingId(), lease.getListingTitle(), lease.getAddress(),
                lease.getUnitName(), lease.getOriginalEndDate(), lease.getCancelledOn());
    }

    private static LeaseCancellationDto toDto(LeaseCancellation cancellation) {
        return new LeaseCancellationDto(cancellation.getLeaseId(), cancellation.getBeforeStart(),
                cancellation.getEndDate(), toDkk(cancellation.getDepositOre()), toDkk(cancellation.getUnpaidOre()),
                toDkk(cancellation.getRefundOre()));
    }

    // øre -> DKK: 350050 -> 3500.5 (sums are made in øre first, so no rounding errors add up)
    private static double toDkk(long ore) {
        return ore / 100.0;
    }
}