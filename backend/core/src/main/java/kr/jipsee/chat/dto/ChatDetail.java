package kr.jipsee.chat.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ChatDetail(
        long id,
        String title,
        String buildingId,
        String buildingName,
        LocalDateTime lastMessageAt,
        List<ChatMessageView> messages) {}
