package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.LeaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface LeaseRepository extends JpaRepository<LeaseEntity, Integer> {

  List<LeaseEntity> findByPeriodIdIn(Collection<Integer> periodIds);

  List<LeaseEntity> findByTenantIdOrderByStartDateDesc(Integer tenantId);

  @Query("select l from LeaseEntity l where l.periodId in "
      + "(select p.id from RentalPeriodEntity p where p.unit.listing.id = :listingId) order by l.startDate")
  List<LeaseEntity> findByListingId(Integer listingId);
}
