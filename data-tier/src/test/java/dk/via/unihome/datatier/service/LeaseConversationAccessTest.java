package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.Participants;
import dk.via.unihome.datatier.repository.ConversationRepository;
import dk.via.unihome.datatier.repository.ConversationRepository.LeaseParticipants;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LeaseConversationAccessTest {

    private static final int TENANT = 2;
    private static final int LANDLORD = 1;

    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final ConversationAccess access = new LeaseConversationAccess(conversations);

    private void leaseSevenIsBetweenTenantAndLandlord() {
        when(conversations.findParticipants(7)).thenReturn(Optional.of(new LeaseParticipants() {
            public Integer getTenantId() {
                return TENANT;
            }

            public Integer getLandlordId() {
                return LANDLORD;
            }
        }));
    }

    private ChatException.Reason refusalFor(int leaseId, int userId) {
        return assertThrows(ChatException.class, () -> access.requireParticipant(leaseId, userId)).reason();
    }

    @Test
    void tenantOfTheLeaseIsAParticipant() {
        leaseSevenIsBetweenTenantAndLandlord();

        assertEquals(new Participants(TENANT, LANDLORD), access.requireParticipant(7, TENANT));
    }

    @Test
    void landlordOfTheLeaseIsAParticipant() {
        leaseSevenIsBetweenTenantAndLandlord();

        assertEquals(new Participants(TENANT, LANDLORD), access.requireParticipant(7, LANDLORD));
    }

    @Test
    void strangerIsNotAParticipant() {
        leaseSevenIsBetweenTenantAndLandlord();

        assertEquals(ChatException.Reason.NOT_PARTICIPANT, refusalFor(7, 3));
    }

    @Test
    void noUserIdIsNotAParticipant() {
        leaseSevenIsBetweenTenantAndLandlord();

        assertEquals(ChatException.Reason.NOT_PARTICIPANT, refusalFor(7, 0));
    }

    @Test
    void unknownLeaseIsNotFound() {
        when(conversations.findParticipants(8)).thenReturn(Optional.empty());

        assertEquals(ChatException.Reason.LEASE_NOT_FOUND, refusalFor(8, TENANT));
    }
}
