package kr.jipsee.chat.dto;

import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.chat.entity.ChatMessage;
import kr.jipsee.chat.entity.ChatRole;

public record ChatMessageView(
        long id,
        ChatRole role,
        String content,
        List<ChatSource> sources,
        List<ChatBuildingLink> buildings,
        LocalDateTime createdAt) {

    public static ChatMessageView from(ChatMessage message) {
        return new ChatMessageView(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getSources() == null ? List.of() : message.getSources(),
                message.getBuildings() == null ? List.of() : message.getBuildings(),
                message.getCreatedAt());
    }
}
