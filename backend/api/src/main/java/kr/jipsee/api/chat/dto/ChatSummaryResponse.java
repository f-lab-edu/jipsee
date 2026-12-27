package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;

public record ChatSummaryResponse(long id, String title, OffsetDateTime lastMessageAt) {}
