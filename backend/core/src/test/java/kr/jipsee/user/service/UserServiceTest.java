package kr.jipsee.user.service;

import static kr.jipsee.user.entity.QUser.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.repository.RestrictedAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class UserServiceTest {

    private static final LocalDateTime RESTRICTED_AT = LocalDateTime.of(2026, 11, 20, 9, 30);

    @Autowired
    UserService userService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    JPAQueryFactory queryFactory;

    @Autowired
    RestrictedAccountRepository restrictedAccountRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from restricted_account");
        jdbcTemplate.update("delete from user");
    }

    @Test
    @DisplayName("제한 계정 기록이 있으면 로그인을 거부하고 사용자 행을 만들지 않음")
    void 제한_계정_기록이_있으면_로그인을_거부하고_사용자_행을_만들지_않음() {
        // given
        insertRestrictedAccount("g-1", RESTRICTED_AT, LocalDateTime.now());

        // when
        Throwable thrown = catchThrowable(() -> userService.loginOrSignUp(Provider.GOOGLE, "g-1"));

        // then
        assertThat(thrown)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_REJECTED));
        assertThat(countUsers()).isZero();
    }

    @Test
    @DisplayName("기록이 없으면 사용자 행을 만들고 있으면 기존 행의 인증 정보를 반환함")
    void 기록이_없으면_사용자_행을_만들고_있으면_기존_행의_인증_정보를_반환함() {
        // when
        AuthUser signedUp = userService.loginOrSignUp(Provider.GOOGLE, "g-1");
        AuthUser loggedIn = userService.loginOrSignUp(Provider.GOOGLE, "g-1");

        // then
        assertThat(loggedIn).isEqualTo(signedUp);
        assertThat(signedUp.provider()).isEqualTo(Provider.GOOGLE);
        assertThat(countUsers()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select id from user where provider_user_id = 'g-1'", Long.class))
                .isEqualTo(signedUp.userId());
    }

    @Test
    @DisplayName("대소문자만 다른 식별자는 서로 다른 사용자이고 제한 계정 기록도 대소문자를 구분함")
    void 대소문자만_다른_식별자는_서로_다른_사용자이고_제한_계정_기록도_대소문자를_구분함() {
        // given
        AuthUser upper = userService.loginOrSignUp(Provider.GOOGLE, "Abc");
        AuthUser lower = userService.loginOrSignUp(Provider.GOOGLE, "abc");
        insertRestrictedAccount("Abc", RESTRICTED_AT, LocalDateTime.now());

        // when
        AuthUser loggedIn = userService.loginOrSignUp(Provider.GOOGLE, "abc");

        // then
        assertThat(countUsers()).isEqualTo(2);
        assertThat(upper.userId()).isNotEqualTo(lower.userId());
        assertThat(loggedIn).isEqualTo(lower);
    }

    @Test
    @DisplayName("인증 정보 조회는 사용자 행이 있으면 인증 정보를 반환하고 없으면 UNAUTHENTICATED 오류를 던짐")
    void 인증_정보_조회는_사용자_행이_있으면_인증_정보를_반환하고_없으면_UNAUTHENTICATED_오류를_던짐() {
        // given
        AuthUser signedUp = userService.loginOrSignUp(Provider.GOOGLE, "g-1");

        // when
        AuthUser found = userService.findAuthUser(signedUp.userId());
        jdbcTemplate.update("delete from user where id = ?", signedUp.userId());
        Throwable thrown = catchThrowable(() -> userService.findAuthUser(signedUp.userId()));

        // then
        assertThat(found).isEqualTo(signedUp);
        assertThat(thrown)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.UNAUTHENTICATED));
    }

    @Test
    @DisplayName("탈퇴는 사용자 행이 없으면 false를 반환함")
    void 탈퇴는_사용자_행이_없으면_false를_반환함() {
        // when
        boolean withdrawn = userService.withdraw(Long.MAX_VALUE);

        // then
        assertThat(withdrawn).isFalse();
    }

    @Test
    @DisplayName("이용 제한 시각이 없는 사용자의 탈퇴는 사용자 행만 삭제함")
    void 이용_제한_시각이_없는_사용자의_탈퇴는_사용자_행만_삭제함() {
        // given
        AuthUser authUser = userService.loginOrSignUp(Provider.GOOGLE, "g-1");

        // when
        boolean withdrawn = userService.withdraw(authUser.userId());

        // then
        assertThat(withdrawn).isTrue();
        assertThat(countUsers()).isZero();
        assertThat(countRestrictedAccounts()).isZero();
    }

    @Test
    @DisplayName("이용 제한 시각이 있는 사용자의 탈퇴는 제한 계정 기록을 남기고 사용자 행을 삭제함")
    void 이용_제한_시각이_있는_사용자의_탈퇴는_제한_계정_기록을_남기고_사용자_행을_삭제함() {
        // given
        AuthUser authUser = userService.loginOrSignUp(Provider.GOOGLE, "g-1");
        jdbcTemplate.update("update user set restricted_at = ? where id = ?", RESTRICTED_AT, authUser.userId());

        // when
        boolean withdrawn = userService.withdraw(authUser.userId());

        // then
        assertThat(withdrawn).isTrue();
        assertThat(countUsers()).isZero();
        List<Map<String, Object>> rows =
                jdbcTemplate.queryForList("select provider, provider_user_id, restricted_at from restricted_account");
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst())
                .containsEntry("provider", "GOOGLE")
                .containsEntry("provider_user_id", "g-1")
                .containsEntry("restricted_at", RESTRICTED_AT);
    }

    @Test
    @DisplayName("탈퇴가 사용자 행을 조회한 뒤의 이용 제한 시각 변경은 탈퇴 커밋까지 대기하고 제한 계정 기록이 남음")
    void 탈퇴가_사용자_행을_조회한_뒤의_이용_제한_시각_변경은_탈퇴_커밋까지_대기하고_제한_계정_기록이_남음() {
        // given
        AuthUser authUser = userService.loginOrSignUp(Provider.GOOGLE, "g-1");
        updateRestrictedAt(authUser.userId(), RESTRICTED_AT);

        // when
        CompletableFuture<Long> update = transactionTemplate.execute(status -> {
            userService.withdraw(authUser.userId());
            CompletableFuture<Long> started = CompletableFuture.supplyAsync(
                    () -> updateRestrictedAt(authUser.userId(), RESTRICTED_AT.plusDays(1)));

            // then
            assertThat(catchThrowable(() -> started.get(1, TimeUnit.SECONDS))).isInstanceOf(TimeoutException.class);
            return started;
        });
        assertThat(update).succeedsWithin(Duration.ofSeconds(10)).isEqualTo(0L);
        assertThat(restrictedAccountRepository.findAll())
                .extracting(RestrictedAccount::getRestrictedAt)
                .containsExactly(RESTRICTED_AT);
    }

    @Test
    @DisplayName("제한 계정 정리는 기준 시각 이전에 생성된 행만 삭제하고 삭제한 행 수를 반환함")
    void 제한_계정_정리는_기준_시각_이전에_생성된_행만_삭제하고_삭제한_행_수를_반환함() {
        // given
        LocalDateTime threshold = LocalDateTime.of(2026, 10, 1, 0, 0);
        insertRestrictedAccount("old", RESTRICTED_AT, threshold.minusDays(1));
        insertRestrictedAccount("recent", RESTRICTED_AT, threshold.plusDays(1));

        // when
        long deleted = userService.deleteRestrictedAccountsCreatedBefore(threshold);

        // then
        assertThat(deleted).isEqualTo(1);
        assertThat(jdbcTemplate.queryForList("select provider_user_id from restricted_account", String.class))
                .containsExactly("recent");
    }

    private void insertRestrictedAccount(String providerUserId, LocalDateTime restrictedAt, LocalDateTime createdAt) {
        jdbcTemplate.update(
                "insert into restricted_account (provider, provider_user_id, restricted_at, created_at)"
                        + " values ('GOOGLE', ?, ?, ?)",
                providerUserId,
                restrictedAt,
                createdAt);
    }

    private long updateRestrictedAt(long userId, LocalDateTime restrictedAt) {
        return transactionTemplate.execute(status -> queryFactory
                .update(user)
                .set(user.restrictedAt, restrictedAt)
                .where(user.id.eq(userId))
                .execute());
    }

    private Integer countUsers() {
        return jdbcTemplate.queryForObject("select count(*) from user", Integer.class);
    }

    private Integer countRestrictedAccounts() {
        return jdbcTemplate.queryForObject("select count(*) from restricted_account", Integer.class);
    }
}
