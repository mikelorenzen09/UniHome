package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.AnnouncementRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcAnnouncementRepository implements AnnouncementRepository {
    private final JdbcClient jdbc;

    @Override
    public List<AnnouncementRecord> findByLandlord(int landlordId) {
        return jdbc.sql("""
                SELECT a.announcement_id, a.listing_id, a.title, a.content, a.created_at
                FROM unihome_eer.announcement a
                JOIN unihome_eer.listing l ON l.listing_id = a.listing_id
                WHERE l.landlord_id = :landlordId AND l.listing_type = 'BUILDING'
                ORDER BY a.created_at DESC, a.announcement_id DESC
                """)
                .param("landlordId", landlordId)
                .query((row, rowNumber) -> readAnnouncement(row, null))
                .list();
    }

    @Override
    public List<AnnouncementRecord> findByTenant(int tenantId, LocalDate today) {
        return jdbc.sql("""
                SELECT a.announcement_id, a.listing_id, a.title, a.content, a.created_at, l.title AS building_title
                FROM unihome_eer.announcement a
                JOIN unihome_eer.listing l ON l.listing_id = a.listing_id
                WHERE l.listing_type = 'BUILDING'
                  AND EXISTS (
                      SELECT 1
                      FROM unihome_eer.lease le
                      JOIN unihome_eer.rental_period rp ON rp.period_id = le.period_id
                      JOIN unihome_eer.unit u ON u.unit_id = rp.unit_id
                      WHERE le.tenant_id = :tenantId
                        AND u.listing_id = l.listing_id
                        AND le.accepted_at <= CURRENT_TIMESTAMP
                        AND le.start_date <= :today
                        AND le.end_date > :today
                  )
                ORDER BY a.created_at DESC, a.announcement_id DESC
                """)
                .param("tenantId", tenantId)
                .param("today", today)
                .query((row, rowNumber) -> readAnnouncement(row, row.getString("building_title")))
                .list();
    }

    @Override
    public Optional<AnnouncementRecord> createForBuildingOwner(int landlordId, int listingId, String title, String message) {
        return jdbc.sql("""
                INSERT INTO unihome_eer.announcement (listing_id, landlord_id, title, content)
                SELECT listing_id, landlord_id, :title, :message
                FROM unihome_eer.listing
                WHERE listing_id = :listingId AND landlord_id = :landlordId AND listing_type = 'BUILDING'
                RETURNING announcement_id, listing_id, title, content, created_at
                """)
                .param("listingId", listingId)
                .param("landlordId", landlordId)
                .param("title", title)
                .param("message", message)
                .query((row, rowNumber) -> readAnnouncement(row, null))
                .optional();
    }

    @Override
    public boolean deleteForBuildingOwner(int landlordId, int announcementId) {
        return jdbc.sql("""
                DELETE FROM unihome_eer.announcement a
                USING unihome_eer.listing l
                WHERE a.announcement_id = :announcementId
                  AND l.listing_id = a.listing_id
                  AND l.landlord_id = :landlordId
                  AND l.listing_type = 'BUILDING'
                """)
                .param("announcementId", announcementId)
                .param("landlordId", landlordId)
                .update() == 1;
    }

    @Override
    public void deleteByListing(int listingId) {
        jdbc.sql("DELETE FROM unihome_eer.announcement WHERE listing_id = :listingId")
                .param("listingId", listingId)
                .update();
    }

    private static AnnouncementRecord readAnnouncement(ResultSet row, String buildingTitle) throws SQLException {
        return new AnnouncementRecord(row.getInt("announcement_id"), row.getInt("listing_id"),
                row.getString("title"), row.getString("content"),
                row.getObject("created_at", OffsetDateTime.class).toInstant(), buildingTitle);
    }
}
