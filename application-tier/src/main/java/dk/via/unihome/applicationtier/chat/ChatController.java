package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// The caller is identified by X-User-Id, which Blazor sets server-side from the login cookie.
// This is only acceptable because this API listens on 127.0.0.1 (local prototype only).
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
  private static final String USER = "X-User-Id";

  private final ChatService chatService;

  @GetMapping("/contacts")
  public List<ChatContactDto> contacts(@RequestHeader(USER) int userId) {
    return chatService.getContacts(userId);
  }

  @GetMapping("/unread-count")
  public UnreadCountDto unreadCount(@RequestHeader(USER) int userId) {
    return chatService.getUnreadCount(userId);
  }

  @GetMapping("/conversations/{leaseId}/messages")
  public List<ChatMessageDto> messages(@RequestHeader(USER) int userId, @PathVariable int leaseId,
                                       @RequestParam(defaultValue = "50") int limit,
                                       @RequestParam(defaultValue = "0") int beforeId) {
    return chatService.getMessages(leaseId, userId, limit, beforeId);
  }

  @PostMapping("/conversations/{leaseId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  public ChatMessageDto send(@RequestHeader(USER) int userId, @PathVariable int leaseId,
                             @RequestBody SendMessageDto body) {
    if (body == null || body.content() == null || body.content().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content is required");
    }
    return chatService.send(leaseId, userId, body.content());
  }

  @PutMapping("/conversations/{leaseId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@RequestHeader(USER) int userId, @PathVariable int leaseId) {
    chatService.markRead(leaseId, userId);
  }
}
