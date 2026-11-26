package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<AccountEntity, Integer> {
    Optional<AccountEntity> findByEmailIgnoreCase(String email);
}
