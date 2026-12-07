package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

  // Each city with listings of this status. Derived query names can't select one column, so this is JPQL.
  @Query("SELECT DISTINCT l.city FROM ListingEntity l WHERE l.status = :status")
  List<String> findCitiesByStatus(@Param("status") String status);

  // What a landlord has posted, except listings with this status, newest first
  List<ListingEntity> findByLandlordIdAndStatusNotOrderByIdDesc(Integer landlordId, String status);
}
