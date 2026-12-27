package kr.jipsee.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "chat_message")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessage extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private ChatRole role;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<ChatSource> sources;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<ChatBuildingLink> buildings;

    @Column(length = 40)
    private String model;

    private Integer inputTokenCount;

    private Integer outputTokenCount;

    private Integer cacheReadTokenCount;

    private Integer cacheWriteTokenCount;

    @Column(precision = 12, scale = 8)
    private BigDecimal cost;

    private ChatMessage(Long chatId, ChatRole role, String content) {
        this.chatId = chatId;
        this.role = role;
        this.content = content;
    }

    public static ChatMessage question(Long chatId, String content) {
        return new ChatMessage(chatId, ChatRole.USER, content);
    }

    public static ChatMessage answer(Long chatId, ChatAnswer answer) {
        ChatMessage message = new ChatMessage(chatId, ChatRole.ASSISTANT, answer.content());
        message.sources = answer.sources();
        message.buildings = answer.buildings();
        message.model = answer.model();
        message.inputTokenCount = answer.inputTokenCount();
        message.outputTokenCount = answer.outputTokenCount();
        message.cacheReadTokenCount = answer.cacheReadTokenCount();
        message.cacheWriteTokenCount = answer.cacheWriteTokenCount();
        message.cost = answer.cost();
        return message;
    }
}
