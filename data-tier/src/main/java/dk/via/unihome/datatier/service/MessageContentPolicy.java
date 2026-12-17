package dk.via.unihome.datatier.service;

import org.springframework.stereotype.Component;

import static dk.via.unihome.datatier.service.ChatException.Reason.INVALID_CONTENT;

/** Rules for message text: 1 to 2000 characters after trimming. */
@Component
public class MessageContentPolicy {
    public static final int MAX_LENGTH = 2000;

    /**
     * Returns the text to store (surrounding whitespace removed).
     *
     * @throws ChatException INVALID_CONTENT if the text is blank or longer than {@link #MAX_LENGTH}
     */
    public String normalise(String content) {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new ChatException(INVALID_CONTENT, "Message must be 1-" + MAX_LENGTH + " characters");
        }
        return text;
    }
}
