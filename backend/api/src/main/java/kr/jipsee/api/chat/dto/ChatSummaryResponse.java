package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.global.TimeZones;

public record ChatSummaryResponse(long id, String title, OffsetDateTime lastMessageAt) {

    public static ChatSummaryResponse from(ChatSummary summary) {
        return new ChatSummaryResponse(
                summary.id(),
                summary.title(),
                summary.lastMessageAt().atZone(TimeZones.SEOUL).toOffsetDateTime());
    }
}
