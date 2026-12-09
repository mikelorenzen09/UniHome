package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.LeaseCancellationRecord;
import dk.via.unihome.datatier.model.LeaseCancelledRecord;
import dk.via.unihome.datatier.model.LeaseRecord;
import dk.via.unihome.datatier.model.RentOptionRecord;
import dk.via.unihome.generated.CancelLeaseRequest;
import dk.via.unihome.generated.GetLeasesResponse;
import dk.via.unihome.generated.GetRentOptionsRequest;
import dk.via.unihome.generated.GetRentOptionsResponse;
import dk.via.unihome.generated.GetTenantLeasesRequest;
import dk.via.unihome.generated.Lease;
import dk.via.unihome.generated.LeaseCancellation;
import dk.via.unihome.generated.RentUnitRequest;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class GrpcLeaseServerTest {

  private static final LocalDate START = LocalDate.of(2027, 2, 1);

  private final LeaseService leaseService = mock(LeaseService.class);
  private final GrpcLeaseServer server = new GrpcLeaseServer(leaseService);

  @SuppressWarnings("unchecked")
  private <T> StreamObserver<T> observer() {
    return mock(StreamObserver.class);
  }

  private static <T> T reply(StreamObserver<T> observer) {
    @SuppressWarnings("unchecked")
    ArgumentCaptor<T> reply = ArgumentCaptor.forClass((Class<T>) Object.class);
    verify(observer).onNext(reply.capture());
    verify(observer).onCompleted();
    return reply.getValue();
  }

  private static Status.Code errorCode(StreamObserver<?> observer) {
    var error = ArgumentCaptor.forClass(Throwable.class);
    verify(observer).onError(error.capture());
    verify(observer, never()).onNext(any());
    verify(observer, never()).onCompleted();
    return ((StatusRuntimeException) error.getValue()).getStatus().getCode();
  }

  private static LeaseRecord lease(int id, LocalDate cancelledOn) {
    return new LeaseRecord(id, 3, 2, "1", START, START.plusYears(1), 500000, 50000, 1000000, "Contract", 5,
        "Harbour house", "Havnegade 12, 8700 Horsens", "Single room", START.plusYears(1), cancelledOn);
  }

  private static RentUnitRequest rentRequest() {
    return RentUnitRequest.newBuilder().setTenantId(2).setListingId(5).setPeriodId(3).setApartmentNumber("1").build();
  }

  private static CancelLeaseRequest cancelRequest() {
    return CancelLeaseRequest.newBuilder().setTenantId(2).setLeaseId(7).build();
  }

  private Status.Code rentErrorFor(RuntimeException exception) {
    when(leaseService.rent(anyInt(), anyInt(), anyInt(), anyString())).thenThrow(exception);
    StreamObserver<Lease> observer = observer();
    server.rentUnit(rentRequest(), observer);
    return errorCode(observer);
  }

  private Status.Code cancelErrorFor(RuntimeException exception) {
    when(leaseService.cancel(2, 7)).thenThrow(exception);
    StreamObserver<LeaseCancellation> observer = observer();
    server.cancelLease(cancelRequest(), observer);
    return errorCode(observer);
  }

  @Test
  void tenantWithoutLeasesGetsAnEmptyList() {
    when(leaseService.getTenantLeases(2)).thenReturn(List.of());
    StreamObserver<GetLeasesResponse> observer = observer();

    server.getTenantLeases(GetTenantLeasesRequest.newBuilder().setTenantId(2).build(), observer);

    assertEquals(0, reply(observer).getLeasesCount());
  }

  @Test
  void oneLeaseIsSentWithAllItsFields() {
    when(leaseService.getTenantLeases(2)).thenReturn(List.of(lease(7, null)));
    StreamObserver<GetLeasesResponse> observer = observer();

    server.getTenantLeases(GetTenantLeasesRequest.newBuilder().setTenantId(2).build(), observer);

    var sent = reply(observer).getLeases(0);
    assertEquals(7, sent.getId());
    assertEquals("2027-02-01", sent.getStartDate());
    assertEquals(500000, sent.getMonthlyRentOre());
    assertEquals("Harbour house", sent.getListingTitle());
    assertEquals("", sent.getCancelledOn());
  }

  @Test
  void manyLeasesKeepTheirOrder() {
    when(leaseService.getTenantLeases(2)).thenReturn(List.of(lease(7, null), lease(8, START), lease(9, null)));
    StreamObserver<GetLeasesResponse> observer = observer();

    server.getTenantLeases(GetTenantLeasesRequest.newBuilder().setTenantId(2).build(), observer);

    var sent = reply(observer).getLeasesList();
    assertEquals(List.of(7, 8, 9), sent.stream().map(Lease::getId).toList());
    assertEquals("2027-02-01", sent.get(1).getCancelledOn());
  }

  @Test
  void listingWithNoFreeApartmentHasNoRentOptions() {
    when(leaseService.getRentOptions(5)).thenReturn(List.of());
    StreamObserver<GetRentOptionsResponse> observer = observer();

    server.getRentOptions(GetRentOptionsRequest.newBuilder().setListingId(5).build(), observer);

    assertEquals(0, reply(observer).getOptionsCount());
  }

  @Test
  void everyRentOptionIsSent() {
    when(leaseService.getRentOptions(5)).thenReturn(List.of(
        new RentOptionRecord(10, 3, List.of("1", "2"),
            Map.of("1", LocalDate.of(2027, 1, 1), "2", LocalDate.of(2027, 3, 31))),
        new RentOptionRecord(11, 4, List.of("3"), Map.of("3", LocalDate.of(2027, 2, 1)))));
    StreamObserver<GetRentOptionsResponse> observer = observer();

    server.getRentOptions(GetRentOptionsRequest.newBuilder().setListingId(5).build(), observer);

    var options = reply(observer).getOptionsList();
    assertEquals(List.of("1", "2"), options.get(0).getApartmentNumbersList());
    assertEquals(4, options.get(1).getPeriodId());
    assertEquals("2", options.get(0).getStartDates(1).getApartmentNumber());
    assertEquals("2027-03-31", options.get(0).getStartDates(1).getStartDate());
  }

  @Test
  void rentOptionsOfAnUnknownListingAreNotFound() {
    when(leaseService.getRentOptions(5)).thenThrow(new ListingNotFoundException(5));
    StreamObserver<GetRentOptionsResponse> observer = observer();

    server.getRentOptions(GetRentOptionsRequest.newBuilder().setListingId(5).build(), observer);

    assertEquals(Status.Code.NOT_FOUND, errorCode(observer));
  }

  @Test
  void rentedApartmentIsSentBack() {
    when(leaseService.rent(2, 5, 3, "1")).thenReturn(lease(7, null));
    StreamObserver<Lease> observer = observer();

    server.rentUnit(rentRequest(), observer);

    assertEquals(7, reply(observer).getId());
  }

  @Test
  void rentingWithoutATenantAccountIsPermissionDenied() {
    assertEquals(Status.Code.PERMISSION_DENIED, rentErrorFor(new NotATenantException(2)));
  }

  @Test
  void rentingInAnUnknownListingIsNotFound() {
    assertEquals(Status.Code.NOT_FOUND, rentErrorFor(new ListingNotFoundException(5)));
  }

  @Test
  void refusedRentIsAFailedPrecondition() {
    assertEquals(Status.Code.FAILED_PRECONDITION, rentErrorFor(new RentException("Not free")));
  }

  @Test
  void sameApartmentRentedAtOnceIsAFailedPrecondition() {
    assertEquals(Status.Code.FAILED_PRECONDITION, rentErrorFor(new DataIntegrityViolationException("unique")));
  }

  @Test
  void cancellationSendsTheRefundTheListingAndTheNotifiedTenants() {
    var cancellation = new LeaseCancellationRecord(7, false, LocalDate.of(2027, 5, 31), 1000000, 550000, 450000);
    when(leaseService.cancel(2, 7)).thenReturn(new LeaseCancelledRecord(cancellation, 5, List.of(3, 4)));
    StreamObserver<LeaseCancellation> observer = observer();

    server.cancelLease(cancelRequest(), observer);

    var sent = reply(observer);
    assertEquals("2027-05-31", sent.getEndDate());
    assertEquals(450000, sent.getRefundOre());
    assertEquals(5, sent.getListingId());
    assertEquals(List.of(3, 4), sent.getNotifiedTenantIdsList());
  }

  @Test
  void cancellationThatFreesNothingNotifiesNobody() {
    var cancellation = new LeaseCancellationRecord(7, true, START, 1000000, 0, 1550000);
    when(leaseService.cancel(2, 7)).thenReturn(new LeaseCancelledRecord(cancellation, 5, List.of()));
    StreamObserver<LeaseCancellation> observer = observer();

    server.cancelLease(cancelRequest(), observer);

    assertEquals(0, reply(observer).getNotifiedTenantIdsCount());
  }

  @Test
  void cancellingAnUnknownLeaseIsNotFound() {
    assertEquals(Status.Code.NOT_FOUND, cancelErrorFor(new LeaseNotFoundException(7)));
  }

  @Test
  void cancellingAnotherTenantsLeaseIsPermissionDenied() {
    assertEquals(Status.Code.PERMISSION_DENIED, cancelErrorFor(new NotYourLeaseException(7)));
  }

  @Test
  void leaseThatCanNoLongerBeCancelledIsAFailedPrecondition() {
    assertEquals(Status.Code.FAILED_PRECONDITION, cancelErrorFor(new CancelLeaseException("Too late")));
  }
}
