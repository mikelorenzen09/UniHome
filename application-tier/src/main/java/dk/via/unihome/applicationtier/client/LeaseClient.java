package dk.via.unihome.applicationtier.client;

import dk.via.unihome.generated.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class LeaseClient
{
  private static final long TIMEOUT_SECONDS = 5;

  private final LeaseServiceGrpc.LeaseServiceBlockingStub stub;

  public LeaseClient(LeaseServiceGrpc.LeaseServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  private LeaseServiceGrpc.LeaseServiceBlockingStub withTimeout()
  {
    return stub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  public List<RentOption> getRentOptions(int listingId)
  {
    GetRentOptionsRequest request = GetRentOptionsRequest.newBuilder().setListingId(listingId).build();
    return withTimeout().getRentOptions(request).getOptionsList();
  }

  public Lease rent(int tenantId, int listingId, int periodId, String apartmentNumber)
  {
    RentUnitRequest request = RentUnitRequest.newBuilder()
        .setTenantId(tenantId).setListingId(listingId).setPeriodId(periodId)
        .setApartmentNumber(apartmentNumber).build();
    return withTimeout().rentUnit(request);
  }

  public List<Lease> getTenantLeases(int tenantId)
  {
    GetTenantLeasesRequest request = GetTenantLeasesRequest.newBuilder().setTenantId(tenantId).build();
    return withTimeout().getTenantLeases(request).getLeasesList();
  }

  public List<RentedApartment> getRentedApartments(int landlordId)
  {
    GetRentedApartmentsRequest request = GetRentedApartmentsRequest.newBuilder().setLandlordId(landlordId).build();
    return withTimeout().getRentedApartments(request).getApartmentsList();
  }

  public LeasePayments getPayments(int tenantId, int leaseId)
  {
    return withTimeout().getLeasePayments(paymentsRequest(tenantId, leaseId));
  }

  public Invoice payNextMonth(int tenantId, int leaseId)
  {
    return withTimeout().payNextMonth(paymentsRequest(tenantId, leaseId));
  }

  public LeaseCancellation previewCancel(int tenantId, int leaseId)
  {
    return withTimeout().previewCancelLease(cancelRequest(tenantId, leaseId));
  }

  public LeaseCancellation cancel(int tenantId, int leaseId)
  {
    return withTimeout().cancelLease(cancelRequest(tenantId, leaseId));
  }

  private static CancelLeaseRequest cancelRequest(int tenantId, int leaseId)
  {
    return CancelLeaseRequest.newBuilder().setTenantId(tenantId).setLeaseId(leaseId).build();
  }

  private static LeasePaymentsRequest paymentsRequest(int tenantId, int leaseId)
  {
    return LeasePaymentsRequest.newBuilder().setTenantId(tenantId).setLeaseId(leaseId).build();
  }
}
