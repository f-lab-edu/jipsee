package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record ChatResponse(
        long id,
        String title,
        OffsetDateTime lastMessageAt,
        String buildingId,
        String buildingName,
        List<ChatMessageResponse> messages) {}
