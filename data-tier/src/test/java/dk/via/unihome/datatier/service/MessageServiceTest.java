package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ChatMessageRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

// Each test runs in a transaction that is rolled back, so nothing is left in the uni_home database.
@SpringBootTest(properties = "spring.grpc.server.port=0")
@Transactional
class MessageServiceTest {

  @Autowired
  private MessageService chat;

  @Autowired
  private JdbcTemplate jdbc;

  private int landlord;
  private int tenant;
  private int stranger;
  private int lease;

  @BeforeEach
  void createLease() {
    landlord = account("LANDLORD");
    tenant = account("TENANT");
    stranger = account("TENANT");
    int listing = jdbc.queryForObject("""
        INSERT INTO unihome_eer.listing(landlord_id,title,description,street,postal_code,city,listing_type,status)
        VALUES (?, 'Test listing','d','s','8700','Horsens','APARTMENT','PUBLISHED') RETURNING listing_id""",
        Integer.class, landlord);
    int unit = jdbc.queryForObject("""
        INSERT INTO unihome_eer.unit(listing_id,name,size,furnished,monthly_rent,fixed_utilities,deposit,status)
        VALUES (?, 'Test unit',10,true,1,0,0,'PUBLISHED') RETURNING unit_id""", Integer.class, listing);
    int period = jdbc.queryForObject("""
        INSERT INTO unihome_eer.rental_period(unit_id,start_date,end_date,status)
        VALUES (?, current_date, current_date + 30, 'OFFERED') RETURNING period_id""", Integer.class, unit);
    lease = jdbc.queryForObject("""
        INSERT INTO unihome_eer.lease(period_id,tenant_id,start_date,end_date,original_end_date,
          monthly_rent,fixed_utilities,deposit,contract_text,accepted_at)
        VALUES (?, ?, current_date, current_date + 30, current_date + 30, 1,0,0,'test', now())
        RETURNING lease_id""", Integer.class, period, tenant);
  }

  @Test
  void tenantMessageIsUnreadForLandlordUntilMarkedRead() {
    ChatMessageRecord sent = chat.sendMessage(lease, tenant, "  Hello  ");

    assertEquals("Hello", sent.content());
    assertEquals(landlord, sent.recipientId());
    assertEquals(1, chat.getUnreadCount(landlord));
    assertEquals(0, chat.getUnreadCount(tenant));

    assertEquals(1, chat.markConversationRead(lease, landlord));
    assertEquals(0, chat.getUnreadCount(landlord));
  }

  @Test
  void markingReadOnlyAffectsTheOtherPartysMessages() {
    chat.sendMessage(lease, tenant, "From tenant");
    chat.sendMessage(lease, landlord, "From landlord");

    assertEquals(1, chat.markConversationRead(lease, tenant));
    assertEquals(1, chat.getUnreadCount(landlord));
  }

  @Test
  void messagesAreReturnedOldestFirstInPages() {
    var first = chat.sendMessage(lease, tenant, "one");
    var second = chat.sendMessage(lease, landlord, "two");
    var third = chat.sendMessage(lease, tenant, "three");

    var all = chat.getMessages(lease, landlord, 0, 0);
    assertEquals(3, all.size());
    assertEquals("one", all.get(0).content());
    assertEquals("three", all.get(2).content());

    var older = chat.getMessages(lease, landlord, 1, third.id());
    assertEquals(1, older.size());
    assertEquals(second.id(), older.getFirst().id());
    assertNotEquals(first.id(), older.getFirst().id());
  }

  @Test
  void contactsShowTheOtherParticipantWithUnreadCount() {
    chat.sendMessage(lease, tenant, "Hi");

    var tenantContacts = chat.getContacts(tenant);
    assertEquals(landlord, tenantContacts.getFirst().contactId());
    assertEquals(lease, tenantContacts.getFirst().conversationId());
    assertEquals(0, tenantContacts.getFirst().unreadCount());

    var landlordContacts = chat.getContacts(landlord);
    assertEquals(tenant, landlordContacts.getFirst().contactId());
    assertEquals(1, landlordContacts.getFirst().unreadCount());
    assertEquals("Hi", landlordContacts.getFirst().lastMessage());
    assertNotNull(landlordContacts.getFirst().lastMessageAt());
  }

  @Test
  void strangerCannotReadOrSend() {
    var send = assertThrows(ChatException.class, () -> chat.sendMessage(lease, stranger, "Hi"));
    assertEquals(ChatException.Reason.NOT_PARTICIPANT, send.reason());
    assertThrows(ChatException.class, () -> chat.getMessages(lease, stranger, 0, 0));
    assertTrue(chat.getContacts(stranger).isEmpty());
  }

  @Test
  void unknownLeaseIsNotFound() {
    var e = assertThrows(ChatException.class, () -> chat.sendMessage(-1, tenant, "Hi"));
    assertEquals(ChatException.Reason.LEASE_NOT_FOUND, e.reason());
  }

  @Test
  void blankAndTooLongMessagesAreRejected() {
    var blank = assertThrows(ChatException.class, () -> chat.sendMessage(lease, tenant, "   "));
    assertEquals(ChatException.Reason.INVALID_CONTENT, blank.reason());
    assertThrows(ChatException.class,
        () -> chat.sendMessage(lease, tenant, "x".repeat(MessageContentPolicy.MAX_LENGTH + 1)));
  }

  private int account(String role) {
    return jdbc.queryForObject("""
        INSERT INTO unihome_eer.account(email,password,first_name,last_name,role)
        VALUES (gen_random_uuid() || '@chat-test.dk','!NO_LOGIN!','Test','User',?) RETURNING account_id""",
        Integer.class, role);
  }
}
