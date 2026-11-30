package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DealGroupRefreshServiceTest {

    @Autowired
    DealGroupRefreshService dealGroupRefreshService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from rent_deal");
        jdbcTemplate.update("delete from sale_deal");
        jdbcTemplate.update("delete from deal_group");
    }

    private void insertRent(String lotNumber, String houseName, LocalDate dealDate) {
        jdbcTemplate.update(
                "insert into rent_deal (sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deposit, monthly_rent) values ('11440', '망원동', ?, ?, 59.99, ?, 30000, 0)",
                lotNumber,
                houseName,
                dealDate);
    }

    private void insertSale(String lotNumber, String houseName, LocalDate dealDate) {
        jdbcTemplate.update(
                "insert into sale_deal (sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deal_amount) values ('11440', '망원동', ?, ?, 84.50, ?, 90000)",
                lotNumber,
                houseName,
                dealDate);
    }

    private List<Map<String, Object>> groups() {
        return jdbcTemplate.queryForList("select lot_number, name, last_deal_date from deal_group order by lot_number");
    }

    @Test
    @DisplayName("갱신하면 전월세와 매매 거래를 지번별 요약으로 deal_group에 채움")
    void 갱신하면_전월세와_매매_거래를_지번별_요약으로_deal_group에_채움() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertSale("1", "가 하이츠", LocalDate.of(2026, 5, 1));
        insertSale("2", "나 빌라", LocalDate.of(2026, 3, 1));
        insertRent(null, "다 빌라", LocalDate.of(2026, 3, 1));

        // when
        dealGroupRefreshService.refresh();

        // then
        assertThat(groups())
                .extracting(
                        group -> group.get("lot_number"),
                        group -> group.get("name"),
                        group -> group.get("last_deal_date").toString())
                .containsExactly(tuple("1", "가 하이츠", "2026-05-01"), tuple("2", "나 빌라", "2026-03-01"));
    }

    @Test
    @DisplayName("다시 갱신하면 거래 테이블의 현재 상태를 반영함")
    void 다시_갱신하면_거래_테이블의_현재_상태를_반영함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertRent("2", "나 빌라", LocalDate.of(2026, 1, 1));
        dealGroupRefreshService.refresh();
        jdbcTemplate.update("delete from rent_deal where lot_number = '2'");
        insertRent("3", "다 빌라", LocalDate.of(2026, 2, 1));

        // when
        dealGroupRefreshService.refresh();

        // then
        assertThat(groups()).extracting(group -> group.get("lot_number")).containsExactly("1", "3");
    }

    @Test
    @DisplayName("거래가 없으면 이전에 채운 deal_group 행을 모두 제거함")
    void 거래가_없으면_이전에_채운_deal_group_행을_모두_제거함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        dealGroupRefreshService.refresh();
        jdbcTemplate.update("delete from rent_deal");

        // when
        dealGroupRefreshService.refresh();

        // then
        assertThat(groups()).isEmpty();
    }
}
