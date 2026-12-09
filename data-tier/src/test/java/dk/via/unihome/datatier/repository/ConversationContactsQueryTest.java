package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.repository.ConversationRepository.ContactView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.grpc.server.port=0")
@Transactional
class ConversationContactsQueryTest {

  @Autowired
  private ConversationRepository conversations;

  @Autowired
  private JdbcTemplate jdbc;

  private int landlord;
  private int period;

  @BeforeEach
  void createListing() {
    landlord = account("LANDLORD", "Landlord");
    int listing = jdbc.queryForObject("""
        INSERT INTO unihome_eer.listing(landlord_id,title,description,street,postal_code,city,listing_type,status,
                                        university_name,university_distance_km)
        VALUES (?, 'Test contacts listing','d','s','8700','Horsens','BUILDING','AVAILABLE','VIA',1.0)
        RETURNING listing_id""", Integer.class, landlord);
    int unit = jdbc.queryForObject("""
        INSERT INTO unihome_eer.unit(listing_id,name,size,furnished,monthly_rent,fixed_utilities,deposit,status,quantity)
        VALUES (?, 'Test room',10,true,1,0,0,'PUBLISHED',5) RETURNING unit_id""", Integer.class, listing);
    period = jdbc.queryForObject("""
        INSERT INTO unihome_eer.rental_period(unit_id,start_date,end_date,status)
        VALUES (?, current_date, current_date + 365, 'OFFERED') RETURNING period_id""", Integer.class, unit);
  }

  private int account(String role, String firstName) {
    return jdbc.queryForObject("""
        INSERT INTO unihome_eer.account(email,password,first_name,last_name,role)
        VALUES (gen_random_uuid() || '@contacts-test.dk','!NO_LOGIN!',?,'Test',?) RETURNING account_id""",
        Integer.class, firstName, role);
  }

  private int lease(int tenant) {
    return jdbc.queryForObject("""
        INSERT INTO unihome_eer.lease(period_id,tenant_id,start_date,end_date,original_end_date,
          monthly_rent,fixed_utilities,deposit,contract_text,accepted_at,apartment_number)
        VALUES (?, ?, current_date, current_date + 365, current_date + 365, 1,0,0,'test', now(), ?)
        RETURNING lease_id""", Integer.class, period, tenant, "Room " + tenant);
  }

  private void message(int lease, int sender, String content, String sentAt, boolean read) {
    jdbc.update("""
        INSERT INTO unihome_eer.message(lease_id,sender_id,content,sent_at,is_read)
        VALUES (?, ?, ?, ?::timestamptz, ?)""", lease, sender, content, sentAt, read);
  }

  private List<Integer> contactIds(int userId) {
    return conversations.findContacts(userId).stream().map(ContactView::getContactId).toList();
  }

  @Test
  void userWithoutLeasesHasNoContacts() {
    assertEquals(List.of(), contactIds(account("TENANT", "Nobody")));
  }

  @Test
  void newestConversationComesFirstAndSilentOnesLast() {
    int anna = account("TENANT", "Anna");
    int bo = account("TENANT", "Bo");
    int carl = account("TENANT", "Carl");
    message(lease(anna), anna, "Old", "2026-12-01T10:00:00Z", false);
    message(lease(bo), bo, "New", "2026-12-08T10:00:00Z", false);
    lease(carl);

    assertEquals(List.of(bo, anna, carl), contactIds(landlord));
  }

  @Test
  void contactShowsTheLatestMessageInUtc() {
    int anna = account("TENANT", "Anna");
    int lease = lease(anna);
    message(lease, anna, "First", "2026-12-01T10:00:00Z", true);
    message(lease, landlord, "Latest", "2026-12-01T11:30:00+01:00", false);

    var contact = conversations.findContacts(landlord).getFirst();

    assertEquals("Latest", contact.getLastMessage());
    assertEquals("2026-12-01T10:30:00.000Z", contact.getLastMessageAt());
  }

  @Test
  void unreadCountsOnlyTheOtherPersonsUnreadMessages() {
    int anna = account("TENANT", "Anna");
    int lease = lease(anna);
    message(lease, anna, "Unread one", "2026-12-01T10:00:00Z", false);
    message(lease, anna, "Unread two", "2026-12-01T10:01:00Z", false);
    message(lease, anna, "Already read", "2026-12-01T10:02:00Z", true);
    message(lease, landlord, "My own", "2026-12-01T10:03:00Z", false);

    assertEquals(2, conversations.findContacts(landlord).getFirst().getUnreadCount());
    assertEquals(1, conversations.findContacts(anna).getFirst().getUnreadCount());
  }

  @Test
  void conversationWithoutMessagesHasNoLastMessage() {
    int anna = account("TENANT", "Anna");
    lease(anna);

    var contact = conversations.findContacts(anna).getFirst();

    assertEquals(landlord, contact.getContactId());
    assertNull(contact.getLastMessage());
    assertNull(contact.getLastMessageAt());
  }

  @Test
  void participantsAreTheTenantAndTheListingsLandlord() {
    int anna = account("TENANT", "Anna");
    var participants = conversations.findParticipants(lease(anna)).orElseThrow();

    assertEquals(anna, participants.getTenantId());
    assertEquals(landlord, participants.getLandlordId());
    assertTrue(conversations.findParticipants(-1).isEmpty());
  }
}
