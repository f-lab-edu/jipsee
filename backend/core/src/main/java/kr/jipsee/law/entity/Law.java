package kr.jipsee.law.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "law")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Law extends BaseEntity {

    @Id
    @Column(columnDefinition = "char(6)")
    private String id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, columnDefinition = "char(19)")
    private String lawKey;

    @Column(nullable = false, columnDefinition = "char(8)")
    private String effectiveDate;

    @Column(nullable = false)
    private LocalDateTime loadedAt;

    private Law(String id, String name, String lawKey, String effectiveDate, LocalDateTime loadedAt) {
        this.id = id;
        this.name = name;
        this.lawKey = lawKey;
        this.effectiveDate = effectiveDate;
        this.loadedAt = loadedAt;
    }

    public static Law create(String id, String name, String lawKey, String effectiveDate, LocalDateTime loadedAt) {
        return new Law(id, name, lawKey, effectiveDate, loadedAt);
    }

    public void update(String name, String lawKey, String effectiveDate, LocalDateTime loadedAt) {
        this.name = name;
        this.lawKey = lawKey;
        this.effectiveDate = effectiveDate;
        this.loadedAt = loadedAt;
    }
}
