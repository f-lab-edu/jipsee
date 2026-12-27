package kr.jipsee.api.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.global.TimeZones;

public record ChatMessageResponse(
        long id,
        ChatRole role,
        String content,
        List<ChatSource> sources,
        List<ChatBuildingLink> buildings,
        OffsetDateTime createdAt) {

    public static ChatMessageResponse from(ChatMessageView message) {
        return new ChatMessageResponse(
                message.id(),
                message.role(),
                message.content(),
                message.sources(),
                message.buildings(),
                message.createdAt().atZone(TimeZones.SEOUL).toOffsetDateTime());
    }
}
