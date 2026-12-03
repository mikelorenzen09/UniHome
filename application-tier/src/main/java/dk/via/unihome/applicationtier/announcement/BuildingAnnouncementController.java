package dk.via.unihome.applicationtier.announcement;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.DeleteBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetTenantAnnouncementsRequest;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/building-announcements")
public class BuildingAnnouncementController {

    private final BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceBlockingStub announcements;

    public BuildingAnnouncementController(GrpcChannelFactory channels) {
        announcements = BuildingAnnouncementServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
    }

    @GetMapping
    public List<AnnouncementDto> getAnnouncements(@CurrentUser int landlordId) {
        try {
            var request = GetBuildingAnnouncementsRequest.newBuilder().setLandlordId(landlordId).build();
            return announcements.withDeadlineAfter(5, TimeUnit.SECONDS).getBuildingAnnouncements(request)
                    .getAnnouncementsList().stream().map(AnnouncementDto::fromProto).toList();
        } catch (StatusRuntimeException e) {
            throw toLandlordHttpException(e);
        }
    }

    @GetMapping("/tenant-feed")
    public List<AnnouncementDto> getTenantFeed(@CurrentUser int tenantId) {
        try {
            var request = GetTenantAnnouncementsRequest.newBuilder().setTenantId(tenantId).build();
            return announcements.withDeadlineAfter(5, TimeUnit.SECONDS).getTenantAnnouncements(request)
                    .getAnnouncementsList().stream().map(AnnouncementDto::fromProto).toList();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only tenants can view this feed.");
            }
            throw unavailable(e);
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementDto createAnnouncement(@CurrentUser int landlordId, @RequestBody AnnouncementDraft draft) {
        if (draft.listingId() <= 0 || draft.title() == null || draft.message() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a building and enter a title and message.");
        }

        try {
            var request = CreateBuildingAnnouncementRequest.newBuilder()
                    .setLandlordId(landlordId)
                    .setListingId(draft.listingId())
                    .setTitle(draft.title())
                    .setMessage(draft.message())
                    .build();

            return AnnouncementDto.fromProto(announcements.withDeadlineAfter(5, TimeUnit.SECONDS)
                    .createBuildingAnnouncement(request));
        } catch (StatusRuntimeException e) {
            throw toLandlordHttpException(e);
        }
    }

    @DeleteMapping("/{announcementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(@CurrentUser int landlordId, @PathVariable int announcementId) {
        if (announcementId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid announcement ID.");
        }

        try {
            var request = DeleteBuildingAnnouncementRequest.newBuilder()
                    .setLandlordId(landlordId)
                    .setAnnouncementId(announcementId)
                    .build();
            announcements.withDeadlineAfter(5, TimeUnit.SECONDS).deleteBuildingAnnouncement(request);
        } catch (StatusRuntimeException e) {
            throw toLandlordHttpException(e);
        }
    }

    private static ResponseStatusException toLandlordHttpException(StatusRuntimeException exception) {
        return switch (exception.getStatus().getCode()) {
            case PERMISSION_DENIED -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Building announcements are only available to the building's landlord.");
            case INVALID_ARGUMENT -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the announcement title and message.");
            case NOT_FOUND -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Announcement not found.");
            default -> unavailable(exception);
        };
    }

    private static ResponseStatusException unavailable(StatusRuntimeException exception) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach the announcement feed.", exception);
    }

    public record AnnouncementDraft(int listingId, String title, String message) {}

    public record AnnouncementDto(int id, int listingId, String title, String message, String createdAt, String buildingTitle) {
        static AnnouncementDto fromProto(BuildingAnnouncement announcement) {
            return new AnnouncementDto(announcement.getId(), announcement.getListingId(), announcement.getTitle(),
                    announcement.getMessage(), announcement.getCreatedAt(), announcement.getBuildingTitle());
        }
    }
}
