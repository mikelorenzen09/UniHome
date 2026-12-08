package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {

    List<NotificationEntity> findByTenantIdOrderByCreatedAtDesc(Integer tenantId);

    long countByTenantIdAndReadFalse(Integer tenantId);

    List<NotificationEntity> findByTenantIdAndReadFalse(Integer tenantId);

    void deleteByUnitIdIn(Collection<Integer> unitIds);
}