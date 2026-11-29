package kr.jipsee.deal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import kr.jipsee.TestcontainersConfiguration;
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
class DealIndexSchemaTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    /** 인덱스 이름을 구분하지 않고 인덱스별 컬럼 순서 목록을 반환함. FULLTEXT 인덱스는 제외함 */
    private Collection<List<String>> btreeIndexColumns(String table) {
        return indexColumns(table, "index_type <> 'FULLTEXT'").values();
    }

    private Collection<List<String>> fulltextIndexColumns(String table) {
        return indexColumns(table, "index_type = 'FULLTEXT'").values();
    }

    private Map<String, List<String>> indexColumns(String table, String condition) {
        return jdbcTemplate
                .queryForList(
                        "select index_name, column_name from information_schema.statistics"
                                + " where table_schema = database() and table_name = ? and " + condition
                                + " order by index_name, seq_in_index",
                        table)
                .stream()
                .collect(Collectors.groupingBy(
                        row -> (String) row.get("INDEX_NAME"),
                        Collectors.mapping(row -> (String) row.get("COLUMN_NAME"), Collectors.toList())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"rent_deal", "sale_deal"})
    @DisplayName("거래 테이블은 (시군구, 계약일) 인덱스와 (시군구, 법정동명, 지번, 계약일) 인덱스를 가짐")
    void 거래_테이블은_시군구_계약일_인덱스와_시군구_법정동명_지번_계약일_인덱스를_가짐(String table) {
        // when
        Collection<List<String>> indexes = btreeIndexColumns(table);

        // then
        assertThat(indexes)
                .contains(
                        List.of("sigungu_code", "deal_date"),
                        List.of("sigungu_code", "legal_dong_name", "lot_number", "deal_date"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"rent_deal", "sale_deal"})
    @DisplayName("거래 테이블에는 house_name FULLTEXT 인덱스가 없음")
    void 거래_테이블에는_house_name_FULLTEXT_인덱스가_없음(String table) {
        // when
        Collection<List<String>> fulltextIndexes = fulltextIndexColumns(table);

        // then
        assertThat(fulltextIndexes).noneMatch(columns -> columns.contains("house_name"));
    }

    @Test
    @DisplayName("deal_group의 기본 키는 (시군구, 법정동명, 지번)이고 그 밖의 B-tree 인덱스는 없으며 name FULLTEXT 인덱스를 가짐")
    void deal_group의_기본_키는_시군구_법정동명_지번이고_그_밖의_B_tree_인덱스는_없으며_name_FULLTEXT_인덱스를_가짐() {
        // when
        Collection<List<String>> btreeIndexes = btreeIndexColumns("deal_group");
        Collection<List<String>> fulltextIndexes = fulltextIndexColumns("deal_group");

        // then
        assertThat(btreeIndexes).containsExactly(List.of("sigungu_code", "legal_dong_name", "lot_number"));
        assertThat(fulltextIndexes).containsExactly(List.of("name"));
    }
}
