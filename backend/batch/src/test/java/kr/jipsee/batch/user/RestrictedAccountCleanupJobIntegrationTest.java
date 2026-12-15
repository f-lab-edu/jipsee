package kr.jipsee.batch.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.common.BatchJobRunner;
import kr.jipsee.batch.common.JobParametersProvider;
import kr.jipsee.global.TimeZones;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.repository.RestrictedAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RestrictedAccountCleanupJobIntegrationTest {

    private static final String JOB = "restrictedAccountCleanupJob";

    @Autowired
    Collection<Job> jobs;

    @Autowired
    Collection<JobParametersProvider> providers;

    @MockitoBean
    Clock clock;

    @Autowired
    JobOperator jobOperator;

    @Autowired
    JobRepository jobRepository;

    @Autowired
    RestrictedAccountRepository restrictedAccountRepository;

    @Autowired
    EntityManager entityManager;

    @Autowired
    TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        restrictedAccountRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("생성 61일이 지난 기록은 삭제하고 59일이 지난 기록은 유지함")
    void 생성_61일이_지난_기록은_삭제하고_59일이_지난_기록은_유지함() {
        // given
        LocalDate runDate = LocalDate.of(2026, 12, 14);
        LocalDate restrictedDate = runDate.minusDays(61);
        insertRestrictedAccount("61-days", restrictedDate, runDate.minusDays(61));
        insertRestrictedAccount("59-days", restrictedDate, runDate.minusDays(59));

        // when
        int exitCode = run(runDate);

        // then
        assertThat(exitCode).isZero();
        assertThat(remaining()).containsExactly("59-days");
    }

    @Test
    @DisplayName("연속된 두 날짜로 실행하면 두 실행 모두 정리를 수행함")
    void 연속된_두_날짜로_실행하면_두_실행_모두_정리를_수행함() {
        // given
        LocalDate firstDate = LocalDate.of(2027, 1, 10);
        LocalDate secondDate = firstDate.plusDays(1);
        insertRestrictedAccount("first", firstDate.minusDays(61), firstDate.minusDays(61));

        // when
        run(firstDate);
        List<String> afterFirst = remaining();
        insertRestrictedAccount("second", secondDate.minusDays(61), secondDate.minusDays(61));
        run(secondDate);

        // then
        assertThat(afterFirst).isEmpty();
        assertThat(remaining()).isEmpty();
    }

    /** 실행일 04:00(KST)로 시계를 고정하고 BatchJobRunner 실행 후 종료 코드 반환 */
    private int run(LocalDate runDate) {
        given(clock.instant())
                .willReturn(runDate.atTime(4, 0).atZone(TimeZones.SEOUL).toInstant());
        given(clock.getZone()).willReturn(TimeZones.SEOUL);
        BatchJobRunner runner = new BatchJobRunner(JOB, jobs, providers, jobOperator, jobRepository);
        runner.run(new DefaultApplicationArguments());
        return runner.getExitCode();
    }

    /** createdAt은 저장할 때 자동 기록되어 JPQL 일괄 update로 변경 */
    private void insertRestrictedAccount(String providerUserId, LocalDate restrictedDate, LocalDate createdDate) {
        LocalDateTime createdAt = createdDate.atTime(12, 0);
        restrictedAccountRepository.save(
                RestrictedAccount.create(Provider.GOOGLE, providerUserId, restrictedDate.atTime(12, 0)));
        transactionTemplate.executeWithoutResult(status -> entityManager
                .createQuery("update RestrictedAccount r set r.createdAt = :createdAt where r.providerUserId = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", providerUserId)
                .executeUpdate());
    }

    private List<String> remaining() {
        return restrictedAccountRepository.findAll().stream()
                .map(RestrictedAccount::getProviderUserId)
                .toList();
    }
}
