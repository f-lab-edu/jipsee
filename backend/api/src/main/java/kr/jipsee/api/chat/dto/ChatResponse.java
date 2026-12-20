package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.global.TimeZones;

public record ChatResponse(
        long id,
        String title,
        OffsetDateTime lastMessageAt,
        String buildingId,
        String buildingName,
        List<ChatMessageResponse> messages) {

    public static ChatResponse from(ChatDetail detail, String buildingName) {
        return new ChatResponse(
                detail.id(),
                detail.title(),
                detail.lastMessageAt().atZone(TimeZones.SEOUL).toOffsetDateTime(),
                detail.buildingId(),
                buildingName,
                detail.messages().stream().map(ChatMessageResponse::from).toList());
    }
}
