package tuke.sk.clearify.chat;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record ChatRequest(List<Message> messages, String context) {
    public record Message(String role, String content) {}

    void validate() {
        if (messages == null || messages.isEmpty() || messages.size() > 12)
            reject();
        int size = context == null ? 0 : context.length();
        if (size > 16000) reject();
        for (Message message : messages) {
            if (message == null || !("user".equals(message.role()) || "assistant".equals(message.role()))
                    || message.content() == null || message.content().isBlank()
                    || message.content().length() > 4000) reject();
            size += message.content().length();
        }
        if (size > 160000 || !"user".equals(messages.getLast().role())) reject();
    }

    private static void reject() {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid chat request");
    }
}
