package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// A conversation is identified by its lease: lease -> rental_period -> unit -> listing gives the landlord.
// Aliases are double-quoted because PostgreSQL lowercases unquoted ones.
public interface MessageRepository extends JpaRepository<MessageEntity, Integer> {

    interface LeaseParticipants {
        Integer getTenantId();
        Integer getLandlordId();
    }

    interface ContactView {
        Integer getLeaseId();
        Integer getContactId();
        String getFirstName();
        String getLastName();
        String getRole();
        String getListingTitle();
        String getUnitName();
        Integer getUnreadCount();
        String getLastMessage();
        String getLastMessageAt();
    }

    String LEASE_JOIN = """
        FROM unihome_eer.lease le
        JOIN unihome_eer.rental_period rp ON rp.period_id = le.period_id
        JOIN unihome_eer.unit u ON u.unit_id = rp.unit_id
        JOIN unihome_eer.listing li ON li.listing_id = u.listing_id
        """;

    @Query(value = "SELECT le.tenant_id AS \"tenantId\", li.landlord_id AS \"landlordId\" "
            + LEASE_JOIN + " WHERE le.lease_id = :leaseId", nativeQuery = true)
    Optional<LeaseParticipants> findParticipants(@Param("leaseId") int leaseId);

    @Query(value = """
        SELECT le.lease_id AS "leaseId", other.account_id AS "contactId",
               other.first_name AS "firstName", other.last_name AS "lastName", other.role AS "role",
               li.title AS "listingTitle", u.name AS "unitName",
               (SELECT count(*)::int FROM unihome_eer.message m
                 WHERE m.lease_id = le.lease_id AND m.sender_id <> :userId AND NOT m.is_read) AS "unreadCount",
               last.content AS "lastMessage",
               to_char(last.sent_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"') AS "lastMessageAt"
        """ + LEASE_JOIN + """
        JOIN unihome_eer.account other
          ON other.account_id = CASE WHEN le.tenant_id = :userId THEN li.landlord_id ELSE le.tenant_id END
        LEFT JOIN LATERAL (
            SELECT m.content, m.sent_at FROM unihome_eer.message m
            WHERE m.lease_id = le.lease_id
            ORDER BY m.sent_at DESC, m.message_id DESC LIMIT 1) last ON true
        WHERE :userId IN (le.tenant_id, li.landlord_id)
        ORDER BY last.sent_at DESC NULLS LAST, other.first_name, le.lease_id
        """, nativeQuery = true)
    List<ContactView> findContacts(@Param("userId") int userId);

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
}
