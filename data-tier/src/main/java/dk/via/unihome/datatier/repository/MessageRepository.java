package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

// Storing and reading messages. Who belongs to a conversation is in ConversationRepository.
public interface MessageRepository extends JpaRepository<MessageEntity, Integer> {

    @Query(value = "SELECT count(*)::int FROM unihome_eer.message m "
            + "JOIN unihome_eer.lease le ON le.lease_id = m.lease_id "
            + "JOIN unihome_eer.rental_period rp ON rp.period_id = le.period_id "
            + "JOIN unihome_eer.unit u ON u.unit_id = rp.unit_id "
            + "JOIN unihome_eer.listing li ON li.listing_id = u.listing_id "
            + "WHERE :userId IN (le.tenant_id, li.landlord_id) "
            + "AND m.sender_id <> :userId AND NOT m.is_read", nativeQuery = true)
    int countUnread(@Param("userId") int userId);

    @Query(value = """
        SELECT * FROM unihome_eer.message
        WHERE lease_id = :leaseId AND (:beforeId = 0 OR message_id < :beforeId)
        ORDER BY sent_at DESC, message_id DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<MessageEntity> findPage(@Param("leaseId") int leaseId, @Param("beforeId") int beforeId,
                                 @Param("limit") int limit);

    @Modifying
    @Query(value = """
        UPDATE unihome_eer.message SET is_read = true
        WHERE lease_id = :leaseId AND sender_id <> :userId AND NOT is_read
        """, nativeQuery = true)
    int markRead(@Param("leaseId") int leaseId, @Param("userId") int userId);

    void deleteByLeaseIdIn(Collection<Integer> leaseIds);
}
