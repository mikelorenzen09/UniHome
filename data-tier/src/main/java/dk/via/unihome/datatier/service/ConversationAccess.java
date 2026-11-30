package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.Participants;

// Decides who may take part in a conversation.
// Today a conversation is a lease; another implementation could allow enquiries about a listing.
public interface ConversationAccess {

    /**
     * Returns the participants of the conversation if the user is one of them.
     *
     * @throws ChatException LEASE_NOT_FOUND if the conversation does not exist,
     *                       NOT_PARTICIPANT if the user is not part of it. Never returns null.
     */
    Participants requireParticipant(int conversationId, int userId);
}
