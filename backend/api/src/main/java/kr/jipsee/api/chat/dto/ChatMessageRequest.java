package kr.jipsee.api.chat.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChatMessageRequest(
        Long chatId,
        String buildingId,
        @NotNull @Size(min = 1, max = 1000) String content,
        String turnstileToken) {

    public ChatMessageRequest {
        content = content == null ? null : content.strip();
    }

    @AssertTrue
    boolean isBuildingOrChat() {
        return chatId == null || buildingId == null;
    }
}
