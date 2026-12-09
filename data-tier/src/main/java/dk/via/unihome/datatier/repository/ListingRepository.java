package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<ListingEntity, Integer> {

  List<ListingEntity> findByStatusOrderByIdDesc(String status);

  Optional<ListingEntity> findByIdAndStatusNot(Integer id, String status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select l from ListingEntity l where l.id = :listingId and l.landlordId = :landlordId")
  Optional<ListingEntity> findOwnedListingForUpdate(int landlordId, int listingId);

  Page<ListingEntity> findByStatus(String status, Pageable pageable);

  Page<ListingEntity> findByStatusAndCityContainingIgnoreCase(String status, String city, Pageable pageable);

  @Query("""
      SELECT l FROM ListingEntity l
      WHERE l.status = :status
        AND LOCATE(LOWER(:city), LOWER(l.city)) > 0
        AND EXISTS (SELECT p.id FROM RentalPeriodEntity p
                    WHERE p.unit.listing = l
                      AND p.unit.status = 'PUBLISHED' AND p.status = 'OFFERED'
                      AND p.unit.monthlyRent + p.unit.fixedUtilities <= :maxPrice
                      AND p.startDate <= :startBy AND p.endDate > :endAfter
                      AND (SELECT COUNT(DISTINCT le.apartmentNumber) FROM LeaseEntity le
                           WHERE le.periodId = p.id
                             AND (le.cancellationNoticeDate IS NULL OR le.endDate > :startBy)) < p.unit.quantity)
      """)
  Page<ListingEntity> findByFilter(@Param("status") String status, @Param("city") String city,
                                   @Param("maxPrice") BigDecimal maxPrice, @Param("startBy") LocalDate startBy,
                                   @Param("endAfter") LocalDate endAfter, Pageable pageable);

  @Query("SELECT DISTINCT l.city FROM ListingEntity l WHERE l.status = :status")
  List<String> findCitiesByStatus(@Param("status") String status);

  List<ListingEntity> findByLandlordIdAndStatusNotOrderByIdDesc(Integer landlordId, String status);
}
