package kr.jipsee.deal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DealSchemaTest {

    private static final LocalDateTime LONG_AGO = LocalDateTime.of(2000, 1, 1, 0, 0);

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from rent_deal");
        jdbcTemplate.update("delete from sale_deal");
        jdbcTemplate.update("delete from collect_status");
    }

    private String nullable(String table, String column) {
        return jdbcTemplate.queryForObject(
                "select is_nullable from information_schema.columns"
                        + " where table_schema = database() and table_name = ? and column_name = ?",
                String.class,
                table,
                column);
    }

    private void insertRent() {
        jdbcTemplate.update("insert into rent_deal (sigungu_code, legal_dong_name, lot_number, exclusive_area,"
                + " deal_date, deposit, monthly_rent) values ('11440', '망원동', '1', 59.99, '2026-09-15', 30000, 0)");
    }

    private void insertSale() {
        jdbcTemplate.update("insert into sale_deal (sigungu_code, legal_dong_name, lot_number, exclusive_area,"
                + " deal_date, deal_amount) values ('11440', '망원동', '1', 84.50, '2026-09-15', 90000)");
    }

    private void insertCollectStatus() {
        jdbcTemplate.update(
                "insert into collect_status (source, loaded_at) values ('RENT_DEAL', '2026-11-19 04:02:00')");
    }

    /** DB 시각 기준으로 최근 1시간 안인지 확인함 */
    private boolean isWithinLastHour(String table, String column) {
        return jdbcTemplate.queryForObject(
                "select " + column + " between now() - interval 1 hour and now() from " + table, Boolean.class);
    }

    private LocalDateTime time(String table, String column) {
        return jdbcTemplate.queryForObject("select " + column + " from " + table, LocalDateTime.class);
    }

    @Test
    @DisplayName("deal_group의 lot_number는 NOT NULL이고 거래 테이블의 lot_number는 null을 허용함")
    void deal_group의_lot_number는_NOT_NULL이고_거래_테이블의_lot_number는_null을_허용함() {
        // when & then
        assertThat(nullable("deal_group", "lot_number")).isEqualTo("NO");
        assertThat(nullable("rent_deal", "lot_number")).isEqualTo("YES");
        assertThat(nullable("sale_deal", "lot_number")).isEqualTo("YES");
    }

    @ParameterizedTest
    @ValueSource(strings = {"rent_deal", "sale_deal", "collect_status"})
    @DisplayName("행을 만들면 created_at과 updated_at이 MySQL 기본값으로 채워짐")
    void 행을_만들면_created_at과_updated_at이_MySQL_기본값으로_채워짐(String table) {
        // when
        switch (table) {
            case "rent_deal" -> insertRent();
            case "sale_deal" -> insertSale();
            default -> insertCollectStatus();
        }

        // then
        assertThat(isWithinLastHour(table, "created_at")).isTrue();
        assertThat(isWithinLastHour(table, "updated_at")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rent_deal", "sale_deal", "collect_status"})
    @DisplayName("행을 수정하면 updated_at이 갱신되고 created_at은 유지함")
    void 행을_수정하면_updated_at이_갱신되고_created_at은_유지함(String table) {
        // given
        switch (table) {
            case "rent_deal" -> insertRent();
            case "sale_deal" -> insertSale();
            default -> insertCollectStatus();
        }
        jdbcTemplate.update("update " + table + " set created_at = ?, updated_at = ?", LONG_AGO, LONG_AGO);
        String change = switch (table) {
            case "rent_deal" -> "deposit = 1";
            case "sale_deal" -> "deal_amount = 1";
            default -> "loaded_at = '2026-12-01 00:00:00'";
        };

        // when
        jdbcTemplate.update("update " + table + " set " + change);

        // then
        assertThat(time(table, "created_at")).isEqualTo(LONG_AGO);
        assertThat(time(table, "updated_at")).isAfter(LONG_AGO);
    }

    @Test
    @DisplayName("deal_group에는 created_at과 updated_at이 없음")
    void deal_group에는_created_at과_updated_at이_없음() {
        // when
        List<String> columns = jdbcTemplate.queryForList(
                "select column_name from information_schema.columns"
                        + " where table_schema = database() and table_name = 'deal_group'",
                String.class);

        // then
        assertThat(columns).doesNotContain("created_at", "updated_at");
    }
}
