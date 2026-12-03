package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AnnouncementRecord;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.DeleteBuildingAnnouncementRequest;
import dk.via.unihome.generated.DeleteBuildingAnnouncementResponse;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsResponse;
import dk.via.unihome.generated.GetTenantAnnouncementsRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.grpc.server.service.GrpcService;

import java.util.List;
import java.util.function.Supplier;

@GrpcService
@RequiredArgsConstructor
public class GrpcBuildingAnnouncementServer extends BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceImplBase {
    private final BuildingAnnouncementService announcements;

    @Override
    public void getBuildingAnnouncements(GetBuildingAnnouncementsRequest request,
                                         StreamObserver<GetBuildingAnnouncementsResponse> observer) {
        respond(observer, () -> toResponse(announcements.getForLandlord(request.getLandlordId())));
    }

    @Override
    public void getTenantAnnouncements(GetTenantAnnouncementsRequest request,
                                       StreamObserver<GetBuildingAnnouncementsResponse> observer) {
        respond(observer, () -> toResponse(announcements.getForTenant(request.getTenantId())));
    }

    @Override
    public void createBuildingAnnouncement(CreateBuildingAnnouncementRequest request,
                                           StreamObserver<BuildingAnnouncement> observer) {
        respond(observer, () -> toProto(announcements.publish(
                request.getLandlordId(), request.getListingId(), request.getTitle(), request.getMessage())));
    }

    @Override
    public void deleteBuildingAnnouncement(DeleteBuildingAnnouncementRequest request,
                                           StreamObserver<DeleteBuildingAnnouncementResponse> observer) {
        respond(observer, () -> {
            announcements.delete(request.getLandlordId(), request.getAnnouncementId());
            return DeleteBuildingAnnouncementResponse.getDefaultInstance();
        });
    }

    private static <T> void respond(StreamObserver<T> observer, Supplier<T> operation) {
        T response;
        try {
            response = operation.get();
        } catch (AnnouncementException e) {
            var status = switch (e.reason()) {
                case ACCESS_DENIED -> Status.PERMISSION_DENIED;
                case INVALID_INPUT -> Status.INVALID_ARGUMENT;
                case NOT_FOUND -> Status.NOT_FOUND;
            };
            observer.onError(status.asRuntimeException());
            return;
        }

        observer.onNext(response);
        observer.onCompleted();
    }

    private static GetBuildingAnnouncementsResponse toResponse(List<AnnouncementRecord> announcements) {
        return GetBuildingAnnouncementsResponse.newBuilder()
                .addAllAnnouncements(announcements.stream().map(GrpcBuildingAnnouncementServer::toProto).toList())
                .build();
    }

    private static BuildingAnnouncement toProto(AnnouncementRecord announcement) {
        var builder = BuildingAnnouncement.newBuilder()
                .setId(announcement.id())
                .setListingId(announcement.listingId())
                .setTitle(announcement.title())
                .setMessage(announcement.message())
                .setCreatedAt(announcement.createdAt().toString());
        if (announcement.buildingTitle() != null) {
            builder.setBuildingTitle(announcement.buildingTitle());
        }
        return builder.build();
    }
}
