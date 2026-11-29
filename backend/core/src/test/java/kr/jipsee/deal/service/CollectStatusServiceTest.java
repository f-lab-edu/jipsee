package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.deal.dto.DataSourceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CollectStatusServiceTest {

    @Autowired
    CollectStatusService collectStatusService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from collect_status");
    }

    @Nested
    @DisplayName("saveLoadedAt")
    class SaveLoadedAt {

        @Test
        @DisplayName("저장한 출처의 loaded_at을 저장함")
        void 저장한_출처의_loaded_at을_저장함() {
            // when
            collectStatusService.saveLoadedAt("RENT_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2, 26));

            // then
            assertThat(jdbcTemplate.queryForObject(
                            "select loaded_at from collect_status where source = 'RENT_DEAL'", LocalDateTime.class))
                    .isEqualTo(LocalDateTime.of(2026, 11, 19, 4, 2, 26));
        }

        @Test
        @DisplayName("같은 출처를 다시 저장하면 행을 늘리지 않고 loaded_at만 바꿈")
        void 같은_출처를_다시_저장하면_행을_늘리지_않고_loaded_at만_바꿈() {
            // given
            collectStatusService.saveLoadedAt("RENT_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2));

            // when
            collectStatusService.saveLoadedAt("RENT_DEAL", LocalDateTime.of(2026, 12, 3, 4, 2));

            // then
            assertThat(collectStatusService.findAll())
                    .containsExactly(new DataSourceStatus("RENT_DEAL", YearMonth.of(2026, 12)));
        }
    }

    @Nested
    @DisplayName("findAll")
    class FindAll {

        @Test
        @DisplayName("출처별 loaded_at의 연월을 기준 월로 반환함")
        void 출처별_loaded_at의_연월을_기준_월로_반환함() {
            // given
            collectStatusService.saveLoadedAt("RENT_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2));
            collectStatusService.saveLoadedAt("SALE_DEAL", LocalDateTime.of(2026, 12, 1, 0, 0));

            // when
            List<DataSourceStatus> result = collectStatusService.findAll();

            // then
            assertThat(result)
                    .containsExactlyInAnyOrder(
                            new DataSourceStatus("RENT_DEAL", YearMonth.of(2026, 11)),
                            new DataSourceStatus("SALE_DEAL", YearMonth.of(2026, 12)));
        }

        @Test
        @DisplayName("행이 없으면 빈 목록을 반환함")
        void 행이_없으면_빈_목록을_반환함() {
            // when
            List<DataSourceStatus> result = collectStatusService.findAll();

            // then
            assertThat(result).isEmpty();
        }
    }
}
