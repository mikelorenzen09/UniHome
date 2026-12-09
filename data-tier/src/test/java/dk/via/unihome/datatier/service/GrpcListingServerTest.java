package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.generated.CreateListingRequest;
import dk.via.unihome.generated.DeleteListingRequest;
import dk.via.unihome.generated.DeleteListingResponse;
import dk.via.unihome.generated.GetListingRequest;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import dk.via.unihome.generated.RentalPeriod;
import dk.via.unihome.generated.Unit;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class GrpcListingServerTest {

  private final ListingService listingService = mock(ListingService.class);
  private final GrpcListingServer server = new GrpcListingServer(listingService);

  @SuppressWarnings("unchecked")
  private final StreamObserver<Listing> observer = mock(StreamObserver.class);

  @SuppressWarnings("unchecked")
  private final StreamObserver<DeleteListingResponse> deleteObserver = mock(StreamObserver.class);

  private static ListingRecord harbourHouse() {
    return new ListingRecord(5, 1, "APARTMENT", "Harbour house", "Rooms by the harbour", "Havnegade 12", "8700",
        "Horsens", "VIA University College", 0.9, List.of(), List.of());
  }

  private static Listing draft(int numberOfRooms, String startDate) {
    return Listing.newBuilder().setType(ListingType.APARTMENT).setTitle("Harbour house")
        .setUniversityName("VIA University College").setUniversityDistanceKm(0.9)
        .addUnits(Unit.newBuilder().setName("Entire apartment").setSizeM2(30).setNumberOfRooms(numberOfRooms)
            .setMonthlyRentOre(500000).setQuantity(1)
            .addPeriods(RentalPeriod.newBuilder().setStartDate(startDate).setEndDate("2028-01-31")))
        .build();
  }

  private ListingRecord createdFrom(Listing draft) {
    when(listingService.createListing(anyInt(), any())).thenReturn(harbourHouse());
    server.createListing(CreateListingRequest.newBuilder().setLandlordId(1).setListing(draft).build(), observer);
    var sent = ArgumentCaptor.forClass(ListingRecord.class);
    verify(listingService).createListing(eq(1), sent.capture());
    return sent.getValue();
  }

  private static Status.Code errorCode(StreamObserver<?> observer) {
    var error = ArgumentCaptor.forClass(Throwable.class);
    verify(observer).onError(error.capture());
    verify(observer, never()).onNext(any());
    return ((StatusRuntimeException) error.getValue()).getStatus().getCode();
  }

  private Status.Code deleteErrorFor(RuntimeException exception) {
    doThrow(exception).when(listingService).deleteListing(1, 5);
    server.deleteListing(DeleteListingRequest.newBuilder().setLandlordId(1).setListingId(5).build(), deleteObserver);
    return errorCode(deleteObserver);
  }

  @Test
  void listingIsSentWithItsUniversity() {
    when(listingService.getListingById(5)).thenReturn(harbourHouse());

    server.getListing(GetListingRequest.newBuilder().setId(5).build(), observer);

    var reply = ArgumentCaptor.forClass(Listing.class);
    verify(observer).onNext(reply.capture());
    assertEquals("VIA University College", reply.getValue().getUniversityName());
    assertEquals(0.9, reply.getValue().getUniversityDistanceKm());
  }

  @Test
  void unknownListingIsNotFound() {
    when(listingService.getListingById(5)).thenReturn(null);

    server.getListing(GetListingRequest.newBuilder().setId(5).build(), observer);

    assertEquals(Status.Code.NOT_FOUND, errorCode(observer));
  }

  @Test
  void newListingReachesTheServiceWithItsUniversity() {
    var created = createdFrom(draft(2, "2027-02-01"));

    assertEquals("VIA University College", created.universityName());
    assertEquals(0.9, created.universityDistanceKm());
    assertEquals(2, created.units().get(0).numberOfRooms());
    assertEquals("2027-02-01", created.units().get(0).periods().get(0).startDate().toString());
  }

  @Test
  void zeroRoomsMeansNotGiven() {
    assertNull(createdFrom(draft(0, "2027-02-01")).units().get(0).numberOfRooms());
  }

  @Test
  void invalidDateIsInvalidArgument() {
    server.createListing(CreateListingRequest.newBuilder().setLandlordId(1)
        .setListing(draft(1, "2027-13-01")).build(), observer);

    assertEquals(Status.Code.INVALID_ARGUMENT, errorCode(observer));
    verifyNoInteractions(listingService);
  }

  @Test
  void deletingWithoutALandlordAccountIsPermissionDenied() {
    assertEquals(Status.Code.PERMISSION_DENIED, deleteErrorFor(new NotALandlordException(1)));
  }

  @Test
  void deletingAnUnknownListingIsNotFound() {
    assertEquals(Status.Code.NOT_FOUND, deleteErrorFor(new ListingNotFoundException(5)));
  }

  @Test
  void deletingARentedListingIsAFailedPrecondition() {
    assertEquals(Status.Code.FAILED_PRECONDITION, deleteErrorFor(new AlreadyRentedException("Rented")));
  }
}
