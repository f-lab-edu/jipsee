package kr.jipsee.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 탈퇴한 이용 제한 사용자. 생성 시각은 탈퇴 시각. 60일 동안 보관 */
@Entity
@Table(name = "restricted_account")
@IdClass(RestrictedAccount.Key.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RestrictedAccount extends BaseEntity {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(30)")
    private Provider provider;

    @Id
    @Column(length = 200)
    private String providerUserId;

    @Column(nullable = false)
    private LocalDateTime restrictedAt;

    private RestrictedAccount(Provider provider, String providerUserId, LocalDateTime restrictedAt) {
        this.provider = provider;
        this.providerUserId = providerUserId;
        this.restrictedAt = restrictedAt;
    }

    public static RestrictedAccount create(Provider provider, String providerUserId, LocalDateTime restrictedAt) {
        return new RestrictedAccount(provider, providerUserId, restrictedAt);
    }

    /** 복합 기본 키 */
    public record Key(Provider provider, String providerUserId) implements Serializable {}
}
