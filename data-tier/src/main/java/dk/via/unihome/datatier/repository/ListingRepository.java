package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ListingRepository extends JpaRepository<ListingEntity, UUID> {
}