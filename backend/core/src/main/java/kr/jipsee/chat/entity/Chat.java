package kr.jipsee.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "chat")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Chat extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(length = 80)
    private String buildingId;

    @Column(nullable = false, length = 40)
    private String title;

    private Chat(Long userId, String buildingId, String title) {
        this.userId = userId;
        this.buildingId = buildingId;
        this.title = title;
    }

    public static Chat create(Long userId, String buildingId, String title) {
        return new Chat(userId, buildingId, title);
    }
}
