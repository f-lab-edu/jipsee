package kr.jipsee.deal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
class DealGroupRefreshRepositoryTest {

    private static final String SIGUNGU = "11440";
    private static final String DONG = "망원동";

    private long nextId = 1;

    @Autowired
    DealGroupRefreshRepository dealGroupRefreshRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from rent_deal");
        jdbcTemplate.update("delete from sale_deal");
        jdbcTemplate.update("delete from deal_group");
        jdbcTemplate.update("delete from building_register");
    }

    private void insertRent(
            String lotNumber, String houseName, LocalDate dealDate, int monthlyRent, String contractType, Long id) {
        jdbcTemplate.update(
                "insert into rent_deal (id, sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deposit, monthly_rent, contract_type)"
                        + " values (?, ?, ?, ?, ?, 59.99, ?, 30000, ?, ?)",
                id,
                SIGUNGU,
                DONG,
                lotNumber,
                houseName,
                dealDate,
                monthlyRent,
                contractType);
    }

    private void insertRent(String lotNumber, String houseName, LocalDate dealDate) {
        insertRent(lotNumber, houseName, dealDate, 0, null, nextId++);
    }

    private void insertSale(String lotNumber, String houseName, LocalDate dealDate, Long id) {
        jdbcTemplate.update(
                "insert into sale_deal (id, sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deal_amount) values (?, ?, ?, ?, ?, 84.50, ?, 90000)",
                id,
                SIGUNGU,
                DONG,
                lotNumber,
                houseName,
                dealDate);
    }

    private void insertSale(String lotNumber, String houseName, LocalDate dealDate) {
        insertSale(lotNumber, houseName, dealDate, nextId++);
    }

    private void insertCancelledSale(String lotNumber, String houseName, LocalDate dealDate) {
        jdbcTemplate.update(
                "insert into sale_deal (id, sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deal_amount, cancellation_type, cancellation_date)"
                        + " values (?, ?, ?, ?, ?, 84.50, ?, 90000, 'O', ?)",
                nextId++,
                SIGUNGU,
                DONG,
                lotNumber,
                houseName,
                dealDate,
                dealDate.plusMonths(1));
    }

    private void insertRegister(String key, String lotNumber, String name) {
        jdbcTemplate.update(
                "insert into building_register (management_register_key, building_id, sigungu_code, legal_dong_code,"
                        + " plat_gb_cd, bun, ji, name) values (?, ?, ?, '10100', '0', '0001', '0000', ?)",
                key,
                SIGUNGU + "-" + DONG + "-" + lotNumber,
                SIGUNGU,
                name);
    }

    private String displayName(String lotNumber) {
        return jdbcTemplate.queryForObject(
                "select display_name from deal_group where lot_number = ?", String.class, lotNumber);
    }

    private String name(String lotNumber) {
        return jdbcTemplate.queryForObject("select name from deal_group where lot_number = ?", String.class, lotNumber);
    }

    private LocalDate date(String column, String lotNumber) {
        return jdbcTemplate.queryForObject(
                "select " + column + " from deal_group where lot_number = ?", LocalDate.class, lotNumber);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    @Test
    @DisplayName("전월세와 매매의 같은 키는 1행이고 lot_number가 null인 거래는 제외함")
    void 전월세와_매매의_같은_키는_1행이고_lot_number가_null인_거래는_제외함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertSale("1", "가 빌라", LocalDate.of(2026, 2, 1));
        insertRent(null, "나 빌라", LocalDate.of(2026, 3, 1), 0, null, nextId++);

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(count("deal_group")).isEqualTo(1);
    }

    @Test
    @DisplayName("display_name은 거래 이름이 없고 비어 있지 않은 건축물대장 건물명이 한 가지일 때만 채움")
    void display_name은_거래_이름이_없고_비어_있지_않은_건축물대장_건물명이_한_가지일_때만_채움() {
        insertRent("1", null, LocalDate.of(2026, 1, 1));
        insertRegister("R1", "1", "행복빌라");
        insertRegister("R2", "1", "행복빌라");
        insertRent("2", "가 빌라", LocalDate.of(2026, 1, 1));
        insertRegister("R3", "2", "행복빌라");
        insertRent("3", null, LocalDate.of(2026, 1, 1));
        insertRegister("R4", "3", "행복빌라");
        insertRegister("R5", "3", "사랑빌라");
        insertRent("4", null, LocalDate.of(2026, 1, 1));
        insertRegister("R6", "4", "");
        insertRegister("R7", "4", null);
        insertRent("5", null, LocalDate.of(2026, 1, 1));
        insertRegister("R8", "5", "");
        insertRegister("R9", "5", "다복빌라");

        String longName = "가".repeat(200);
        insertRent("6", null, LocalDate.of(2026, 1, 1));
        insertRegister("R10", "6", longName);

        dealGroupRefreshRepository.rebuild();

        assertThat(displayName("1")).isEqualTo("행복빌라");
        assertThat(displayName("2")).isNull();
        assertThat(displayName("3")).isNull();
        assertThat(displayName("4")).isNull();
        assertThat(displayName("5")).isEqualTo("다복빌라");
        assertThat(displayName("6")).isEqualTo(longName);
    }

    @Test
    @DisplayName("last_deal_date는 전월세와 매매 전체의 최댓값임")
    void last_deal_date는_전월세와_매매_전체의_최댓값임() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertSale("1", "가 빌라", LocalDate.of(2026, 5, 1));
        insertRent("1", "가 빌라", LocalDate.of(2026, 3, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(date("last_deal_date", "1")).isEqualTo(LocalDate.of(2026, 5, 1));
    }

    @Test
    @DisplayName("latest_new_jeonse_date는 월세가 0이고 계약 구분이 신규인 거래의 최댓값이고 없으면 null임")
    void latest_new_jeonse_date는_월세가_0이고_계약_구분이_신규인_거래의_최댓값이고_없으면_null임() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1), 0, "신규", nextId++);
        insertRent("1", "가 빌라", LocalDate.of(2026, 2, 1), 0, "신규", nextId++);
        insertRent("1", "가 빌라", LocalDate.of(2026, 3, 1), 0, "갱신", nextId++);
        insertRent("1", "가 빌라", LocalDate.of(2026, 4, 1), 50, "신규", nextId++);
        insertSale("1", "가 빌라", LocalDate.of(2026, 5, 1));
        insertRent("2", "나 빌라", LocalDate.of(2026, 1, 1), 0, "갱신", nextId++);
        insertSale("3", "다 빌라", LocalDate.of(2026, 1, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(date("latest_new_jeonse_date", "1")).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(date("latest_new_jeonse_date", "2")).isNull();
        assertThat(date("latest_new_jeonse_date", "3")).isNull();
    }

    @Test
    @DisplayName("name은 가장 늦은 계약일의 글자 포함 이름이고 같은 날은 전월세가 우선함")
    void name은_가장_늦은_계약일의_글자_포함_이름이고_같은_날은_전월세가_우선함() {
        // given
        insertRent("1", "옛 빌라", LocalDate.of(2026, 1, 1));
        insertRent("1", "새 빌라", LocalDate.of(2026, 3, 1));
        insertSale("2", "매매 빌라", LocalDate.of(2026, 3, 1));
        insertRent("2", "전월세 빌라", LocalDate.of(2026, 3, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isEqualTo("새 빌라");
        assertThat(name("2")).isEqualTo("전월세 빌라");
    }

    @Test
    @DisplayName("name은 같은 날 매매의 id가 더 커도 전월세의 이름임")
    void name은_같은_날_매매의_id가_더_커도_전월세의_이름임() {
        // given
        insertRent("1", "전월세 빌라", LocalDate.of(2026, 3, 1), 0, null, 10L);
        insertSale("1", "매매 빌라", LocalDate.of(2026, 3, 1), 20L);

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isEqualTo("전월세 빌라");
    }

    @Test
    @DisplayName("name은 같은 날 같은 출처이면 큰 id의 이름임")
    void name은_같은_날_같은_출처이면_큰_id의_이름임() {
        // given
        insertRent("1", "작은 id 빌라", LocalDate.of(2026, 3, 1), 0, null, 10L);
        insertRent("1", "큰 id 빌라", LocalDate.of(2026, 3, 1), 0, null, 20L);

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isEqualTo("큰 id 빌라");
    }

    @Test
    @DisplayName("name은 가장 늦은 거래가 자리표시이면 이전 이름이고 전부 자리표시이면 null임")
    void name은_가장_늦은_거래가_자리표시이면_이전_이름이고_전부_자리표시이면_null임() {
        // given
        insertRent("1", "이전 빌라", LocalDate.of(2026, 1, 1));
        insertRent("1", "373-3", LocalDate.of(2026, 3, 1));
        insertRent("2", "373-3", LocalDate.of(2026, 3, 1));
        insertRent("3", null, LocalDate.of(2026, 3, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isEqualTo("이전 빌라");
        assertThat(name("2")).isNull();
        assertThat(name("3")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"(254-301)", "373-3", "", " ", "ㅋㅋ", "é", "ＡＢ"})
    @DisplayName("글자(한글, 영문)가 없는 house_name은 name이 null임")
    void 글자_한글_영문가_없는_house_name은_name이_null임(String houseName) {
        // given
        insertRent("1", houseName, LocalDate.of(2026, 1, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"101동", "k", "A동 빌라", "가"})
    @DisplayName("글자(한글, 영문)가 있는 house_name은 그대로 name이 됨")
    void 글자_한글_영문가_있는_house_name은_그대로_name이_됨(String houseName) {
        // given
        insertRent("1", houseName, LocalDate.of(2026, 1, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(name("1")).isEqualTo(houseName);
    }

    @Test
    @DisplayName("해제된 매매가 가장 늦은 거래이면 last_deal_date에 포함함")
    void 해제된_매매가_가장_늦은_거래이면_last_deal_date에_포함함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertCancelledSale("1", "가 빌라", LocalDate.of(2026, 5, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(date("last_deal_date", "1")).isEqualTo(LocalDate.of(2026, 5, 1));
    }

    @Test
    @DisplayName("다시 실행하면 사라진 거래의 건물을 제거함")
    void 다시_실행하면_사라진_거래의_건물을_제거함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        insertRent("2", "나 빌라", LocalDate.of(2026, 1, 1));
        dealGroupRefreshRepository.rebuild();
        jdbcTemplate.update("delete from rent_deal where lot_number = '2'");

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(jdbcTemplate.queryForList("select lot_number from deal_group", String.class))
                .containsExactly("1");
    }

    @Test
    @DisplayName("거래가 바뀌지 않았으면 다시 실행해도 같은 결과임")
    void 거래가_바뀌지_않았으면_다시_실행해도_같은_결과임() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1), 0, "신규", nextId++);
        insertSale("1", "가 하이츠", LocalDate.of(2026, 5, 1));
        dealGroupRefreshRepository.rebuild();
        List<Map<String, Object>> first = jdbcTemplate.queryForList("select * from deal_group");

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(jdbcTemplate.queryForList("select * from deal_group")).isEqualTo(first);
    }

    @Test
    @DisplayName("이전 갱신이 중간에 실패해 임시 테이블이 남아 있어도 다시 실행하면 성공함")
    void 이전_갱신이_중간에_실패해_임시_테이블이_남아_있어도_다시_실행하면_성공함() {
        // given
        insertRent("1", "가 빌라", LocalDate.of(2026, 1, 1));
        jdbcTemplate.execute("create table deal_group_new like deal_group");
        jdbcTemplate.execute("create table deal_group_old like deal_group");

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(count("deal_group")).isEqualTo(1);
    }

    @Test
    @DisplayName("교체한 deal_group에서 A동과 in FULLTEXT 검색이 일치함")
    void 교체한_deal_group에서_A동과_in_FULLTEXT_검색이_일치함() {
        // given
        insertRent("1", "A동 빌라", LocalDate.of(2026, 1, 1));
        insertRent("2", "in 빌라", LocalDate.of(2026, 1, 1));
        insertRent("3", "푸른 빌라", LocalDate.of(2026, 1, 1));

        // when
        dealGroupRefreshRepository.rebuild();

        // then
        assertThat(search("+\"A동\"")).containsExactly("A동 빌라");
        assertThat(search("+\"in\"")).containsExactly("in 빌라");
    }

    private List<String> search(String booleanQuery) {
        return jdbcTemplate.queryForList(
                "select name from deal_group where match(name) against(? in boolean mode)", String.class, booleanQuery);
    }
}
