package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.UnitEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnitRepository extends JpaRepository<UnitEntity, Integer> {
}
