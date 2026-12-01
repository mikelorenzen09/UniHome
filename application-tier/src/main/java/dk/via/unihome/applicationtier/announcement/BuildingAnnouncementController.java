package dk.via.unihome.applicationtier.announcement;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import io.grpc.StatusRuntimeException;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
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
            throw toHttpException(e);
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
            throw toHttpException(e);
        }
    }

    private static ResponseStatusException toHttpException(StatusRuntimeException exception) {
        return switch (exception.getStatus().getCode()) {
            case PERMISSION_DENIED -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Building announcements are only available to the building's landlord.");
            case INVALID_ARGUMENT -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the announcement title and message.");
            default -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach the announcement feed.", exception);
        };
    }

    public record AnnouncementDraft(int listingId, String title, String message) {}

    public record AnnouncementDto(int id, int listingId, String title, String message, String createdAt) {
        static AnnouncementDto fromProto(BuildingAnnouncement announcement) {
            return new AnnouncementDto(announcement.getId(), announcement.getListingId(), announcement.getTitle(),
                    announcement.getMessage(), announcement.getCreatedAt());
        }
    }
}
