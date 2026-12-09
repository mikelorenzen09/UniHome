package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AnnouncementRecord;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsResponse;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GrpcBuildingAnnouncementServerTest {

    private final BuildingAnnouncementService announcementService = mock(BuildingAnnouncementService.class);
    private final GrpcBuildingAnnouncementServer server = new GrpcBuildingAnnouncementServer(announcementService);

    @SuppressWarnings("unchecked")
    private final StreamObserver<GetBuildingAnnouncementsResponse> listObserver = mock(StreamObserver.class);

    @SuppressWarnings("unchecked")
    private final StreamObserver<BuildingAnnouncement> observer = mock(StreamObserver.class);

    private static AnnouncementRecord announcement(int id, String buildingTitle) {
        return new AnnouncementRecord(id, 5, "Water off", "No water on Monday.", Instant.EPOCH, buildingTitle);
    }

    private static GetBuildingAnnouncementsRequest landlord() {
        return GetBuildingAnnouncementsRequest.newBuilder().setLandlordId(1).build();
    }

    private List<BuildingAnnouncement> sentList() {
        var reply = ArgumentCaptor.forClass(GetBuildingAnnouncementsResponse.class);
        verify(listObserver).onNext(reply.capture());
        verify(listObserver).onCompleted();
        return reply.getValue().getAnnouncementsList();
    }

    @Test
    void noAnnouncementsGiveAnEmptyList() {
        when(announcementService.getForLandlord(1)).thenReturn(List.of());

        server.getBuildingAnnouncements(landlord(), listObserver);

        assertEquals(List.of(), sentList());
    }

    @Test
    void oneAnnouncementIsSentWithAllItsFields() {
        when(announcementService.getForLandlord(1)).thenReturn(List.of(announcement(3, "Harbour house")));

        server.getBuildingAnnouncements(landlord(), listObserver);

        var sent = sentList().get(0);
        assertEquals(3, sent.getId());
        assertEquals("No water on Monday.", sent.getMessage());
        assertEquals("1970-01-01T00:00:00Z", sent.getCreatedAt());
        assertEquals("Harbour house", sent.getBuildingTitle());
    }

    @Test
    void manyAnnouncementsKeepTheirOrder() {
        when(announcementService.getForLandlord(1))
                .thenReturn(List.of(announcement(3, "A"), announcement(2, "B"), announcement(1, "C")));

        server.getBuildingAnnouncements(landlord(), listObserver);

        assertEquals(List.of(3, 2, 1), sentList().stream().map(BuildingAnnouncement::getId).toList());
    }

    @Test
    void missingBuildingTitleIsSentAsEmpty() {
        when(announcementService.publish(1, 5, "Water off", "No water on Monday."))
                .thenReturn(announcement(3, null));

        server.createBuildingAnnouncement(CreateBuildingAnnouncementRequest.newBuilder().setLandlordId(1)
                .setListingId(5).setTitle("Water off").setMessage("No water on Monday.").build(), observer);

        var reply = ArgumentCaptor.forClass(BuildingAnnouncement.class);
        verify(observer).onNext(reply.capture());
        assertEquals("", reply.getValue().getBuildingTitle());
    }

    @ParameterizedTest
    @CsvSource({"ACCESS_DENIED, PERMISSION_DENIED", "INVALID_INPUT, INVALID_ARGUMENT", "NOT_FOUND, NOT_FOUND"})
    void everyRefusalHasItsOwnStatus(AnnouncementException.Reason reason, Status.Code expected) {
        when(announcementService.getForLandlord(1)).thenThrow(new AnnouncementException(reason));

        server.getBuildingAnnouncements(landlord(), listObserver);

        var error = ArgumentCaptor.forClass(Throwable.class);
        verify(listObserver).onError(error.capture());
        verify(listObserver, never()).onNext(any());
        assertEquals(expected, ((StatusRuntimeException) error.getValue()).getStatus().getCode());
    }
}
