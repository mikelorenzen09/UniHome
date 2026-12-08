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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
public class GrpcBuildingAnnouncementServer extends BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceImplBase {
    private static final Logger LOG = LoggerFactory.getLogger(GrpcBuildingAnnouncementServer.class);

    private final BuildingAnnouncementService announcementService;

    public GrpcBuildingAnnouncementServer(BuildingAnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @Override
    public void getBuildingAnnouncements(GetBuildingAnnouncementsRequest request,
                                         StreamObserver<GetBuildingAnnouncementsResponse> responseObserver) {
        List<AnnouncementRecord> announcements;
        try {
            announcements = announcementService.getForLandlord(request.getLandlordId());
        } catch (AnnouncementException e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
            return;
        }
        responseObserver.onNext(AnnouncementMapper.toResponse(announcements));
        LOG.info("{} announcement(s) of landlord [{}] retrieved", announcements.size(), request.getLandlordId());
        responseObserver.onCompleted();
    }

    @Override
    public void getTenantAnnouncements(GetTenantAnnouncementsRequest request,
                                       StreamObserver<GetBuildingAnnouncementsResponse> responseObserver) {
        List<AnnouncementRecord> announcements;
        try {
            announcements = announcementService.getForTenant(request.getTenantId());
        } catch (AnnouncementException e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
            return;
        }
        responseObserver.onNext(AnnouncementMapper.toResponse(announcements));
        LOG.info("{} announcement(s) for tenant [{}] retrieved", announcements.size(), request.getTenantId());
        responseObserver.onCompleted();
    }

    @Override
    public void createBuildingAnnouncement(CreateBuildingAnnouncementRequest request,
                                           StreamObserver<BuildingAnnouncement> responseObserver) {
        AnnouncementRecord announcement;
        try {
            announcement = announcementService.publish(
                    request.getLandlordId(), request.getListingId(), request.getTitle(), request.getMessage());
        } catch (AnnouncementException e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
            return;
        }
        responseObserver.onNext(AnnouncementMapper.toProto(announcement));
        LOG.info("Announcement [{}] published by landlord [{}]", announcement.id(), request.getLandlordId());
        responseObserver.onCompleted();
    }

    @Override
    public void deleteBuildingAnnouncement(DeleteBuildingAnnouncementRequest request,
                                           StreamObserver<DeleteBuildingAnnouncementResponse> responseObserver) {
        try {
            announcementService.delete(request.getLandlordId(), request.getAnnouncementId());
        } catch (AnnouncementException e) {
            responseObserver.onError(toStatus(e).asRuntimeException());
            return;
        }
        responseObserver.onNext(DeleteBuildingAnnouncementResponse.getDefaultInstance());
        LOG.info("Announcement [{}] deleted by landlord [{}]", request.getAnnouncementId(), request.getLandlordId());
        responseObserver.onCompleted();
    }

    private static Status toStatus(AnnouncementException e) {
        return switch (e.reason()) {
            case ACCESS_DENIED -> Status.PERMISSION_DENIED;
            case INVALID_INPUT -> Status.INVALID_ARGUMENT;
            case NOT_FOUND -> Status.NOT_FOUND;
        };
    }

    private static class AnnouncementMapper {
        static GetBuildingAnnouncementsResponse toResponse(List<AnnouncementRecord> announcements) {
            return GetBuildingAnnouncementsResponse.newBuilder()
                    .addAllAnnouncements(announcements.stream().map(AnnouncementMapper::toProto).toList())
                    .build();
        }

        static BuildingAnnouncement toProto(AnnouncementRecord announcement) {
            return BuildingAnnouncement.newBuilder()
                    .setId(announcement.id())
                    .setListingId(announcement.listingId())
                    .setTitle(announcement.title())
                    .setMessage(announcement.message())
                    .setCreatedAt(announcement.createdAt().toString())
                    .setBuildingTitle(announcement.buildingTitle() == null ? "" : announcement.buildingTitle())
                    .build();
        }
    }
}
