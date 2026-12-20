package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.entity.ChatMessage;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.global.TimeZones;

public record ChatMessageResponse(
        long id,
        ChatRole role,
        String content,
        List<ChatSource> sources,
        List<ChatBuildingLink> buildings,
        OffsetDateTime createdAt) {

    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getSources() == null ? List.of() : message.getSources(),
                message.getBuildings() == null ? List.of() : message.getBuildings(),
                message.getCreatedAt().atZone(TimeZones.SEOUL).toOffsetDateTime());
    }
}
