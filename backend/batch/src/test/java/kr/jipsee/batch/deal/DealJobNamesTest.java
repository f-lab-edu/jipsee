package kr.jipsee.batch.deal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.ListableStepLocator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Jenkins가 Job 이름으로 실행하고 deal_group 갱신 Step이 일일 Job에만 있는지 확인(tech-spec 검색, 묶음 갱신) */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DealJobNamesTest {

    @Autowired
    Map<String, Job> jobs;

    @Test
    @DisplayName("Jenkins가 실행하는 Job 7개가 등록되어 있음")
    void Jenkins가_실행하는_Job_7개가_등록되어_있음() {
        assertThat(jobs.values().stream().map(Job::getName))
                .containsExactlyInAnyOrder(
                        "dailyRentCollectJob",
                        "dailySaleCollectJob",
                        "initialRentLoadJob",
                        "initialSaleLoadJob",
                        "restrictedAccountCleanupJob",
                        "dailyLawCollectJob",
                        "monthlyBuildingRegisterJob");
    }

    @Test
    @DisplayName("일일 Job은 마지막 Step이 dealGroupRefreshStep임")
    void 일일_Job은_마지막_Step이_dealGroupRefreshStep임() {
        assertThat(stepNames("dailyRentCollectJob")).last().isEqualTo("dealGroupRefreshStep");
        assertThat(stepNames("dailySaleCollectJob")).last().isEqualTo("dealGroupRefreshStep");
    }

    @Test
    @DisplayName("초기 적재 Job은 dealGroupRefreshStep이 없음")
    void 초기_적재_Job은_dealGroupRefreshStep이_없음() {
        assertThat(stepNames("initialRentLoadJob")).doesNotContain("dealGroupRefreshStep");
        assertThat(stepNames("initialSaleLoadJob")).doesNotContain("dealGroupRefreshStep");
    }

    private List<String> stepNames(String jobName) {
        Job job = jobs.values().stream()
                .filter(candidate -> candidate.getName().equals(jobName))
                .findFirst()
                .orElseThrow();
        return List.copyOf(((ListableStepLocator) job).getStepNames());
    }
}
