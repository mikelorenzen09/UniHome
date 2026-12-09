package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.InvoiceRecord;
import dk.via.unihome.datatier.model.LeaseCancellationRecord;
import dk.via.unihome.datatier.model.LeaseCancelledRecord;
import dk.via.unihome.datatier.model.LeasePaymentsRecord;
import dk.via.unihome.datatier.model.LeaseRecord;
import dk.via.unihome.datatier.model.RentOptionRecord;
import dk.via.unihome.datatier.model.RentedApartmentRecord;
import dk.via.unihome.generated.CancelLeaseRequest;
import dk.via.unihome.generated.GetLeasesResponse;
import dk.via.unihome.generated.GetListingLeasesRequest;
import dk.via.unihome.generated.GetRentOptionsRequest;
import dk.via.unihome.generated.GetRentOptionsResponse;
import dk.via.unihome.generated.GetRentedApartmentsRequest;
import dk.via.unihome.generated.GetRentedApartmentsResponse;
import dk.via.unihome.generated.GetTenantLeasesRequest;
import dk.via.unihome.generated.Invoice;
import dk.via.unihome.generated.Lease;
import dk.via.unihome.generated.LeaseCancellation;
import dk.via.unihome.generated.LeasePayments;
import dk.via.unihome.generated.LeasePaymentsRequest;
import dk.via.unihome.generated.LeaseServiceGrpc;
import dk.via.unihome.generated.RentOption;
import dk.via.unihome.generated.RentUnitRequest;
import dk.via.unihome.generated.RentedApartment;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.grpc.server.service.GrpcService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@GrpcService
public class GrpcLeaseServer extends LeaseServiceGrpc.LeaseServiceImplBase {
  private static final Logger LOG = LoggerFactory.getLogger(GrpcLeaseServer.class);

  private final LeaseService leaseService;

  public GrpcLeaseServer(LeaseService leaseService) {
    this.leaseService = leaseService;
  }

  @Override
  public void getRentOptions(GetRentOptionsRequest request, StreamObserver<GetRentOptionsResponse> responseObserver) {
    List<RentOptionRecord> options;
    try {
      options = leaseService.getRentOptions(request.getListingId());
    } catch (ListingNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = GetRentOptionsResponse.newBuilder();
    for (var option : options) {
      response.addOptions(RentOption.newBuilder()
          .setUnitId(option.unitId())
          .setPeriodId(option.periodId())
          .addAllApartmentNumbers(option.apartmentNumbers())
          .putAllStartDates(option.startDates().entrySet().stream()
              .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().toString()))));
    }
    responseObserver.onNext(response.build());
    responseObserver.onCompleted();
  }

  @Override
  public void rentUnit(RentUnitRequest request, StreamObserver<Lease> responseObserver) {
    LeaseRecord lease;
    try {
      lease = leaseService.rent(request.getTenantId(), request.getListingId(), request.getPeriodId(),
          request.getApartmentNumber());
    } catch (NotATenantException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (ListingNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (RentException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (DataIntegrityViolationException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION
          .withDescription("This apartment is already rented for this period.").asRuntimeException());
      return;
    }
    responseObserver.onNext(toProto(lease));
    LOG.info("Lease [{}] created for tenant [{}], period [{}], apartment \"{}\"",
        lease.id(), lease.tenantId(), lease.periodId(), lease.apartmentNumber());
    responseObserver.onCompleted();
  }

  @Override
  public void getTenantLeases(GetTenantLeasesRequest request, StreamObserver<GetLeasesResponse> responseObserver) {
    var leases = leaseService.getTenantLeases(request.getTenantId());
    responseObserver.onNext(toProto(leases));
    responseObserver.onCompleted();
  }

  @Override
  public void getListingLeases(GetListingLeasesRequest request, StreamObserver<GetLeasesResponse> responseObserver) {
    List<LeaseRecord> leases;
    try {
      leases = leaseService.getListingLeases(request.getLandlordId(), request.getListingId());
    } catch (ListingNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    responseObserver.onNext(toProto(leases));
    responseObserver.onCompleted();
  }

  @Override
  public void getRentedApartments(GetRentedApartmentsRequest request,
                                  StreamObserver<GetRentedApartmentsResponse> responseObserver) {
    List<RentedApartmentRecord> apartments;
    try {
      apartments = leaseService.getRentedApartments(request.getLandlordId());
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = GetRentedApartmentsResponse.newBuilder();
    for (var apartment : apartments) {
      response.addApartments(RentedApartment.newBuilder()
          .setPeriodId(apartment.periodId())
          .setApartmentNumber(apartment.apartmentNumber())
          .setTenantName(apartment.tenantName())
          .setStartDate(apartment.startDate().toString())
          .setEndDate(apartment.endDate().toString()));
    }
    responseObserver.onNext(response.build());
    responseObserver.onCompleted();
  }

  @Override
  public void getLeasePayments(LeasePaymentsRequest request, StreamObserver<LeasePayments> responseObserver) {
    LeasePaymentsRecord payments;
    try {
      payments = leaseService.getPayments(request.getTenantId(), request.getLeaseId());
    } catch (LeaseNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = LeasePayments.newBuilder().setNextPaymentPayable(payments.nextPaymentPayable());
    for (var invoice : payments.invoices()) {
      response.addInvoices(toProto(invoice));
    }
    if (payments.nextPayment() != null) response.setNextPayment(toProto(payments.nextPayment()));
    responseObserver.onNext(response.build());
    responseObserver.onCompleted();
  }

  @Override
  public void payNextMonth(LeasePaymentsRequest request, StreamObserver<Invoice> responseObserver) {
    InvoiceRecord invoice;
    try {
      invoice = leaseService.payNextMonth(request.getTenantId(), request.getLeaseId());
    } catch (LeaseNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (PaymentException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (DataIntegrityViolationException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION
          .withDescription("This month is already paid.").asRuntimeException());
      return;
    }
    responseObserver.onNext(toProto(invoice));
    LOG.info("Invoice [{}] paid for lease [{}], {} to {}",
        invoice.id(), invoice.leaseId(), invoice.periodStart(), invoice.periodEnd());
    responseObserver.onCompleted();
  }

  @Override
  public void previewCancelLease(CancelLeaseRequest request, StreamObserver<LeaseCancellation> responseObserver) {
    LeaseCancellationRecord cancellation;
    try {
      cancellation = leaseService.previewCancel(request.getTenantId(), request.getLeaseId());
    } catch (LeaseNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (NotYourLeaseException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (CancelLeaseException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    responseObserver.onNext(toProto(cancellation));
    responseObserver.onCompleted();
  }

  @Override
  public void cancelLease(CancelLeaseRequest request, StreamObserver<LeaseCancellation> responseObserver) {
    LeaseCancelledRecord cancelled;
    try {
      cancelled = leaseService.cancel(request.getTenantId(), request.getLeaseId());
    } catch (LeaseNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (NotYourLeaseException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (CancelLeaseException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var cancellation = cancelled.cancellation();
    responseObserver.onNext(toProto(cancellation).toBuilder()
        .setListingId(cancelled.listingId())
        .addAllNotifiedTenantIds(cancelled.notifiedTenantIds())
        .build());
    LOG.info("Lease [{}] cancelled by tenant [{}], ends {}, {} tenant(s) notified", cancellation.leaseId(),
        request.getTenantId(), cancellation.endDate(), cancelled.notifiedTenantIds().size());
    responseObserver.onCompleted();
  }

  private static LeaseCancellation toProto(LeaseCancellationRecord cancellation) {
    return LeaseCancellation.newBuilder()
        .setLeaseId(cancellation.leaseId())
        .setBeforeStart(cancellation.beforeStart())
        .setEndDate(cancellation.endDate().toString())
        .setDepositOre(cancellation.depositOre())
        .setUnpaidOre(cancellation.unpaidOre())
        .setRefundOre(cancellation.refundOre())
        .build();
  }

  private static Invoice toProto(InvoiceRecord invoice) {
    return Invoice.newBuilder()
        .setId(invoice.id())
        .setLeaseId(invoice.leaseId())
        .setPeriodStart(invoice.periodStart().toString())
        .setPeriodEnd(invoice.periodEnd().toString())
        .setDueDate(invoice.dueDate().toString())
        .setRentOre(invoice.rentOre())
        .setUtilitiesOre(invoice.utilitiesOre())
        .setDepositOre(invoice.depositOre())
        .setPaidAt(invoice.paidAt() == null ? "" : invoice.paidAt().toString())
        .build();
  }

  private static GetLeasesResponse toProto(List<LeaseRecord> leases) {
    var response = GetLeasesResponse.newBuilder();
    for (var lease : leases) {
      response.addLeases(toProto(lease));
    }
    return response.build();
  }

  private static Lease toProto(LeaseRecord lease) {
    return Lease.newBuilder()
        .setId(lease.id())
        .setPeriodId(lease.periodId())
        .setTenantId(lease.tenantId())
        .setApartmentNumber(lease.apartmentNumber())
        .setStartDate(lease.startDate().toString())
        .setEndDate(lease.endDate().toString())
        .setMonthlyRentOre(lease.monthlyRentOre())
        .setFixedUtilitiesOre(lease.fixedUtilitiesOre())
        .setDepositOre(lease.depositOre())
        .setContractText(lease.contractText())
        .setListingId(lease.listingId())
        .setListingTitle(lease.listingTitle())
        .setAddress(lease.address())
        .setUnitName(lease.unitName())
        .setOriginalEndDate(lease.originalEndDate().toString())
        .setCancelledOn(lease.cancelledOn() == null ? "" : lease.cancelledOn().toString())
        .build();
  }
}
