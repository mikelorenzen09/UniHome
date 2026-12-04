package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.InvoiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, Integer> {

  List<InvoiceEntity> findByLeaseIdOrderByPeriodStart(Integer leaseId);

  void deleteByLeaseIdIn(Collection<Integer> leaseIds);
}
