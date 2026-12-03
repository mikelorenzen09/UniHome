package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<ListingEntity, Integer> {

  List<ListingEntity> findByStatusOrderByIdDesc(String status);

  Optional<ListingEntity> findByIdAndStatus(Integer id, String status);

  // What a landlord has posted with this status, newest first
  List<ListingEntity> findByLandlordIdAndStatusOrderByIdDesc(Integer landlordId, String status);
}
