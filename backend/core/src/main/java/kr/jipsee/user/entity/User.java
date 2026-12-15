package kr.jipsee.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 사용자. 이용 제한 시각이 있으면 이용 제한 사용자 */
@Entity
@Table(name = "user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private Provider provider;

    @Column(nullable = false, length = 200)
    private String providerUserId;

    private LocalDateTime restrictedAt;

    private User(Provider provider, String providerUserId) {
        this.provider = provider;
        this.providerUserId = providerUserId;
    }

    public static User create(Provider provider, String providerUserId) {
        return new User(provider, providerUserId);
    }
}
