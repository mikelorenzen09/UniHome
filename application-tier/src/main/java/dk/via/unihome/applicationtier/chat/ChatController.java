package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.*;
import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * The chat of a lease, open to its tenant and landlord. The user comes from the X-User-Id header.
 * Errors (see ChatErrorHandler): 400 invalid message, 403 not a participant, 404 lease not found,
 * 503 data tier unavailable, 504 timeout.
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

  private final ChatService chatService;

  @GetMapping("/contacts")
  public List<ChatContactDto> contacts(@CurrentUser int userId) {
    return chatService.getContacts(userId);
  }

  @GetMapping("/unread-count")
  public UnreadCountDto unreadCount(@CurrentUser int userId) {
    return chatService.getUnreadCount(userId);
  }

  @GetMapping("/conversations/{leaseId}/messages")
  public List<ChatMessageDto> messages(@CurrentUser int userId, @PathVariable int leaseId,
                                       @RequestParam(defaultValue = "50") int limit,
                                       @RequestParam(defaultValue = "0") int beforeId) {
    return chatService.getMessages(leaseId, userId, limit, beforeId);
  }

  @PostMapping("/conversations/{leaseId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  public ChatMessageDto send(@CurrentUser int userId, @PathVariable int leaseId,
                             @RequestBody SendMessageDto body) {
    if (body == null || body.content() == null || body.content().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content is required");
    }
    return chatService.send(leaseId, userId, body.content());
  }

  @PutMapping("/conversations/{leaseId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@CurrentUser int userId, @PathVariable int leaseId) {
    chatService.markRead(leaseId, userId);
  }
}
