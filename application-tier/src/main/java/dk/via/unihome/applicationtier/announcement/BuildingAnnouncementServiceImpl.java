package dk.via.unihome.applicationtier.announcement;

import dk.via.unihome.applicationtier.client.BuildingAnnouncementClient;
import dk.via.unihome.applicationtier.listing.NotALandlordException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
import dk.via.unihome.generated.BuildingAnnouncement;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BuildingAnnouncementServiceImpl implements BuildingAnnouncementService {

    private final BuildingAnnouncementClient announcementClient;

    public BuildingAnnouncementServiceImpl(BuildingAnnouncementClient announcementClient) {
        this.announcementClient = announcementClient;
    }

    @Override
    public List<AnnouncementDto> getLandlordAnnouncements(int landlordId) {
        try {
            return announcementClient.getLandlordAnnouncements(landlordId).stream()
                    .map(BuildingAnnouncementServiceImpl::toDto)
                    .toList();
        } catch (StatusRuntimeException e) {
            throw landlordError(e);
        }
    }

    @Override
    public List<AnnouncementDto> getTenantAnnouncements(int tenantId) {
        try {
            return announcementClient.getTenantAnnouncements(tenantId).stream()
                    .map(BuildingAnnouncementServiceImpl::toDto)
                    .toList();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotATenantException();
            throw new AnnouncementsUnavailableException(e);
        }
    }

    @Override
    public AnnouncementDto createAnnouncement(int landlordId, CreateAnnouncementDto announcement) {
        if (announcement.listingId() <= 0 || announcement.title() == null || announcement.message() == null)
            throw new InvalidAnnouncementException("Choose a building and enter a title and message.");
        try {
            return toDto(announcementClient.createAnnouncement(landlordId, announcement.listingId(),
                    announcement.title(), announcement.message()));
        } catch (StatusRuntimeException e) {
            throw landlordError(e);
        }
    }

    @Override
    public void deleteAnnouncement(int landlordId, int announcementId) {
        if (announcementId <= 0) throw new InvalidAnnouncementException("Invalid announcement ID.");
        try {
            announcementClient.deleteAnnouncement(landlordId, announcementId);
        } catch (StatusRuntimeException e) {
            throw landlordError(e);
        }
    }

    private static RuntimeException landlordError(StatusRuntimeException e) {
        return switch (e.getStatus().getCode()) {
            case PERMISSION_DENIED -> new NotALandlordException();
            case INVALID_ARGUMENT -> new InvalidAnnouncementException("Check the announcement title and message.");
            case NOT_FOUND -> new AnnouncementNotFoundException();
            default -> new AnnouncementsUnavailableException(e);
        };
    }

    private static AnnouncementDto toDto(BuildingAnnouncement announcement) {
        return new AnnouncementDto(announcement.getId(), announcement.getListingId(), announcement.getTitle(),
                announcement.getMessage(), announcement.getCreatedAt(), announcement.getBuildingTitle());
    }
}
