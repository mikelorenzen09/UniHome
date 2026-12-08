package dk.via.unihome.applicationtier.announcement;

import java.util.List;

public interface BuildingAnnouncementService {

    List<AnnouncementDto> getLandlordAnnouncements(int landlordId);

    List<AnnouncementDto> getTenantAnnouncements(int tenantId);

    AnnouncementDto createAnnouncement(int landlordId, CreateAnnouncementDto announcement);

    void deleteAnnouncement(int landlordId, int announcementId);
}
