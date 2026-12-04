package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.AnnouncementRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AnnouncementRepository {
    List<AnnouncementRecord> findByLandlord(int landlordId);

    List<AnnouncementRecord> findByTenant(int tenantId, LocalDate today);

    Optional<AnnouncementRecord> createForBuildingOwner(int landlordId, int listingId, String title, String message);

    boolean deleteForBuildingOwner(int landlordId, int announcementId);

    void deleteByListing(int listingId);
}
