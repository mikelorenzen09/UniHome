package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<ListingEntity, Integer> {

  List<ListingEntity> findByStatusOrderByIdDesc(String status);

  Optional<ListingEntity> findByIdAndStatus(Integer id, String status);

  // Everything a landlord has posted, newest first
  List<ListingEntity> findByLandlordIdOrderByIdDesc(Integer landlordId);

  // One page of listings with this status. Spring Data adds LIMIT/OFFSET from the Pageable
  // and runs a COUNT query for the total.
  Page<ListingEntity> findByStatus(String status, Pageable pageable);
}
