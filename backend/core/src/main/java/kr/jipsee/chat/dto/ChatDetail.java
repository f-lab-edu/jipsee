package kr.jipsee.chat.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ChatDetail(
        long id, String title, String buildingId, LocalDateTime lastMessageAt, List<ChatMessageView> messages) {}
