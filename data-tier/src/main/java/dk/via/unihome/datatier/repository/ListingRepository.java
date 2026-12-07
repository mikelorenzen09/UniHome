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

  // Any listing except those with this status
  Optional<ListingEntity> findByIdAndStatusNot(Integer id, String status);

  // Publishing an announcement, renting and deleting the listing all take this lock.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select l from ListingEntity l where l.id = :listingId and l.landlordId = :landlordId")
  Optional<ListingEntity> findOwnedListingForUpdate(int landlordId, int listingId);

  // One page of listings with this status. Spring Data adds LIMIT/OFFSET from the Pageable
  // and runs a COUNT query for the total.
  Page<ListingEntity> findByStatus(String status, Pageable pageable);

  // The same, only listings whose city contains the text, ignoring letter case ("aarhus" finds "Aarhus C")
  Page<ListingEntity> findByStatusAndCityContainingIgnoreCase(String status, String city, Pageable pageable);

  // Listings with an apartment type that costs at most maxPrice a month (rent + utilities) and has a rental period
  // that starts on startBy or earlier, ends after endAfter and still has a free apartment.
  // One and the same apartment type and period must match everything. An empty city matches every city.
  @Query("""
      SELECT l FROM ListingEntity l
      WHERE l.status = :status
        AND LOCATE(LOWER(:city), LOWER(l.city)) > 0
        AND EXISTS (SELECT p.id FROM RentalPeriodEntity p
                    WHERE p.unit.listing = l
                      AND p.unit.status = 'PUBLISHED' AND p.status = 'OFFERED'
                      AND p.unit.monthlyRent + p.unit.fixedUtilities <= :maxPrice
                      AND p.startDate <= :startBy AND p.endDate > :endAfter
                      AND (SELECT COUNT(le) FROM LeaseEntity le
                           WHERE le.periodId = p.id AND le.cancellationNoticeDate IS NULL) < p.unit.quantity)
      """)
  Page<ListingEntity> findByFilter(@Param("status") String status, @Param("city") String city,
                                   @Param("maxPrice") BigDecimal maxPrice, @Param("startBy") LocalDate startBy,
                                   @Param("endAfter") LocalDate endAfter, Pageable pageable);

  // Each city with listings of this status. Derived query names can't select one column, so this is JPQL.
  @Query("SELECT DISTINCT l.city FROM ListingEntity l WHERE l.status = :status")
  List<String> findCitiesByStatus(@Param("status") String status);

  // What a landlord has posted, except listings with this status, newest first
  List<ListingEntity> findByLandlordIdAndStatusNotOrderByIdDesc(Integer landlordId, String status);
}
