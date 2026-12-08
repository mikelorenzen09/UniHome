package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.SavedListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SavedListingRepository extends JpaRepository<SavedListingEntity, Integer> {

  boolean existsByTenantIdAndListingIdAndUnitIdIsNull(Integer tenantId, Integer listingId);

  List<SavedListingEntity> findByTenantIdAndUnitIdIsNullOrderByIdDesc(Integer tenantId);

  void deleteByTenantIdAndListingIdAndUnitIdIsNull(Integer tenantId, Integer listingId);

  void deleteByListingId(Integer listingId);

  void deleteByUnitIdIn(Collection<Integer> unitIds);

  List<SavedListingEntity> findByListingIdAndUnitIdIsNull(Integer listingId);
}
