package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.Participants;
import dk.via.unihome.datatier.repository.ConversationRepository;
import org.springframework.stereotype.Component;

import static dk.via.unihome.datatier.service.ChatException.Reason.LEASE_NOT_FOUND;
import static dk.via.unihome.datatier.service.ChatException.Reason.NOT_PARTICIPANT;

/** One conversation per lease, open only to its tenant and landlord. */
@Component
public class LeaseConversationAccess implements ConversationAccess {
    private final ConversationRepository conversations;

    public LeaseConversationAccess(ConversationRepository conversations) {
        this.conversations = conversations;
    }

    @Override
    public Participants requireParticipant(int leaseId, int userId) {
        var lease = conversations.findParticipants(leaseId)
                .orElseThrow(() -> new ChatException(LEASE_NOT_FOUND, "Lease " + leaseId + " not found"));
        var participants = new Participants(lease.getTenantId(), lease.getLandlordId());
        if (!participants.includes(userId)) {
            throw new ChatException(NOT_PARTICIPANT, "Not part of this conversation");
        }
        return participants;
    }
}
