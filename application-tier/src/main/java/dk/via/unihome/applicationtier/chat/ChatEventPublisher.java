package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.MessageSentEvent;

public interface ChatEventPublisher {

  /**
   * Called after the message has been stored. Implementations must never throw:
   * if publishing fails, only the live notification is lost (clients re-sync from the database).
   */
  void messageSent(MessageSentEvent event);
}
