package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AnnouncementEntity;
import dk.via.unihome.datatier.model.AnnouncementRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.AnnouncementRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import static dk.via.unihome.datatier.service.AnnouncementException.Reason.*;

@Service
@RequiredArgsConstructor
public class BuildingAnnouncementService {
    private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");
    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final AccountRepository accounts;
    private final AnnouncementRepository announcements;
    private final ListingRepository listings;

    @Transactional(readOnly = true)
    public List<AnnouncementRecord> getForLandlord(int landlordId) {
        requireRole(landlordId, "LANDLORD");
        return announcements.findByLandlord(landlordId).stream()
                .map(BuildingAnnouncementService::toRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementRecord> getForTenant(int tenantId) {
        requireRole(tenantId, "TENANT");
        var now = OffsetDateTime.now(DENMARK);
        return announcements.findByTenant(tenantId, now.toLocalDate(), now);
    }

    @Transactional
    public AnnouncementRecord publish(int landlordId, int listingId, String title, String message) {
        requireRole(landlordId, "LANDLORD");
        if (listingId <= 0 || title == null || message == null) {
            throw new AnnouncementException(INVALID_INPUT);
        }

        var cleanTitle = title.strip();
        var cleanMessage = message.strip();
        if (cleanTitle.isEmpty() || cleanTitle.length() > MAX_TITLE_LENGTH
                || cleanMessage.isEmpty() || cleanMessage.length() > MAX_MESSAGE_LENGTH) {
            throw new AnnouncementException(INVALID_INPUT);
        }

        var building = listings.findOwnedListingForUpdate(landlordId, listingId)
                .filter(listing -> "BUILDING".equals(listing.getListingType()))
                .orElseThrow(() -> new AnnouncementException(ACCESS_DENIED));

        var announcement = new AnnouncementEntity();
        announcement.setListingId(building.getId());
        announcement.setLandlordId(landlordId);
        announcement.setTitle(cleanTitle);
        announcement.setContent(cleanMessage);
        return toRecord(announcements.saveAndFlush(announcement));
    }

    @Transactional
    public void delete(int landlordId, int announcementId) {
        requireRole(landlordId, "LANDLORD");
        if (announcementId <= 0) {
            throw new AnnouncementException(INVALID_INPUT);
        }
        if (announcements.deleteForBuildingOwner(landlordId, announcementId) == 0) {
            throw new AnnouncementException(NOT_FOUND);
        }
    }

    private static AnnouncementRecord toRecord(AnnouncementEntity announcement) {
        return new AnnouncementRecord(announcement.getId(), announcement.getListingId(),
                announcement.getTitle(), announcement.getContent(), announcement.getCreatedAt(), null);
    }

    private void requireRole(int accountId, String role) {
        accounts.findById(accountId).filter(account -> role.equals(account.getRole()))
                .orElseThrow(() -> new AnnouncementException(ACCESS_DENIED));
    }
}
