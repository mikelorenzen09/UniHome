package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.AnnouncementEntity;
import dk.via.unihome.datatier.model.AnnouncementRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<AnnouncementEntity, Integer> {
    @Query("""
            select a from AnnouncementEntity a
            join ListingEntity l on l.id = a.listingId
            where l.landlordId = :landlordId and l.listingType = 'BUILDING'
            order by a.createdAt desc, a.id desc
            """)
    List<AnnouncementEntity> findByLandlord(int landlordId);

    @Query("""
            select new dk.via.unihome.datatier.model.AnnouncementRecord(
                a.id, a.listingId, a.title, a.content, a.createdAt, l.title)
            from AnnouncementEntity a
            join ListingEntity l on l.id = a.listingId
            where l.listingType = 'BUILDING'
              and exists (
                  select 1 from LeaseEntity le
                  join RentalPeriodEntity rp on rp.id = le.periodId
                  where le.tenantId = :tenantId
                    and rp.unit.listing.id = l.id
                    and le.acceptedAt <= :now
                    and le.startDate <= :today
                    and le.endDate > :today
              )
            order by a.createdAt desc, a.id desc
            """)
    List<AnnouncementRecord> findByTenant(int tenantId, LocalDate today, OffsetDateTime now);

    @Modifying
    @Query("""
            delete from AnnouncementEntity a
            where a.id = :announcementId
              and exists (
                  select 1 from ListingEntity l
                  where l.id = a.listingId and l.landlordId = :landlordId and l.listingType = 'BUILDING'
              )
            """)
    int deleteForBuildingOwner(int landlordId, int announcementId);

    void deleteByListingId(int listingId);
}
