package kr.jipsee.region;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

class RegionServiceTest {

    private static final String HEADER = "법정동코드,시도명,시군구명,읍면동명,리명,순번,생성일자";

    /** 법정동 CSV 형식의 행(코드, 시도명, 시군구명, 읍면동명, 리명 순서)으로 사전을 구성함 */
    private static RegionService serviceOf(String... rows) {
        String csv = HEADER + "\n"
                + Stream.of(rows).map(row -> row + ",1,1988-04-23\n").collect(Collectors.joining());

        return new RegionService(new LegalDongCsvRepository(new ByteArrayResource(csv.getBytes(UTF_8))));
    }

    private static RegionService realService() {
        return new RegionService(new LegalDongCsvRepository());
    }

    @Test
    @DisplayName("시도와 읍면동과 하위 구가 있는 시를 빼고 시군구 코드를 오름차순으로 도출함")
    void 시도와_읍면동과_하위_구가_있는_시를_빼고_시군구_코드를_오름차순으로_도출함() {
        RegionService service = serviceOf(
                "1100000000,서울특별시,,,",
                "1111000000,서울특별시,종로구,,",
                "1111010100,서울특별시,종로구,청운동,",
                "4111000000,경기도,수원시,,",
                "4111100000,경기도,수원시 장안구,,",
                "4374000000,충청북도,영동군,,",
                "4374500000,충청북도,증평군,,");

        List<String> codes = service.sigunguCodes();

        assertThat(codes).containsExactly("11110", "41111", "43740", "43745");
    }

    @Test
    @DisplayName("실제 법정동 CSV에서 5자리 시군구 코드를 중복 없이 오름차순으로 도출함")
    void 실제_법정동_CSV에서_5자리_시군구_코드를_중복_없이_오름차순으로_도출함() {
        assertThat(realService().sigunguCodes())
                .isNotEmpty()
                .allMatch(code -> code.matches("\\d{5}"))
                .doesNotHaveDuplicates()
                .isSorted();
    }

    @Test
    @DisplayName("실제 CSV의 시군구명을 반환함")
    void 실제_CSV의_시군구명을_반환함() {
        // given
        RegionService service = realService();

        // when & then
        assertThat(service.sigunguName("11440")).isEqualTo("마포구");
        assertThat(service.sigunguName("11380")).isEqualTo("은평구");
        assertThat(service.sigunguName("11620")).isEqualTo("관악구");
    }

    @Test
    @DisplayName("하위 구가 있는 시의 구는 공백 없는 표기를 반환함")
    void 하위_구가_있는_시의_구는_공백_없는_표기를_반환함() {
        // given
        RegionService service = realService();

        // when
        String name = service.sigunguName("41111");

        // then
        assertThat(name).isEqualTo("수원시장안구");
    }

    @Test
    @DisplayName("시군구 코드 목록에서 빠진 상위 시의 이름도 반환함")
    void 시군구_코드_목록에서_빠진_상위_시의_이름도_반환함() {
        // given
        RegionService service = serviceOf("4111000000,경기도,수원시,,", "4111100000,경기도,수원시 장안구,,");

        // when
        String name = service.sigunguName("41110");

        // then
        assertThat(name).isEqualTo("수원시");
    }

    @Test
    @DisplayName("상위 시 이름은 하위 구 코드 전부로 풀리고 하위 구는 전체 이름과 짧은 이름 모두 같은 코드로 풀림")
    void 상위_시_이름은_하위_구_코드_전부로_풀리고_하위_구는_전체_이름과_짧은_이름_모두_같은_코드로_풀림() {
        // given
        RegionService service = realService();

        // when & then
        assertThat(service.sigunguCodesByName("수원시")).containsExactlyInAnyOrder("41111", "41113", "41115", "41117");
        assertThat(service.sigunguCodesByName("수원시장안구")).containsExactly("41111");
        assertThat(service.sigunguCodesByName("장안구")).containsExactly("41111");
        assertThat(service.sigunguCodesByName("마포구")).containsExactly("11440");
        assertThat(service.sigunguCodesByName("없는구")).isEmpty();
    }

    @Test
    @DisplayName("같은 시군구명이 여러 시도에 있으면 코드를 모두 반환함")
    void 같은_시군구명이_여러_시도에_있으면_코드를_모두_반환함() {
        // given
        RegionService service = realService();

        // when
        List<String> codes = service.sigunguCodesByName("중구");

        // then
        assertThat(codes).contains("11140", "26110", "27110").doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("같은 법정동명이 여러 시군구에 있으면 쌍을 모두 반환하고 없는 이름은 빈 목록임")
    void 같은_법정동명이_여러_시군구에_있으면_쌍을_모두_반환하고_없는_이름은_빈_목록임() {
        // given
        RegionService service = realService();

        // when & then
        assertThat(service.legalDongsByName("신사동"))
                .contains(new LegalDong("11380", "신사동"), new LegalDong("11680", "신사동"));
        assertThat(service.legalDongsByName("망원동")).containsExactly(new LegalDong("11440", "망원동"));
        assertThat(service.legalDongsByName("없는동")).isEmpty();
    }

    @Test
    @DisplayName("읍면동 행만 법정동으로 풀리고 리 행이 있어도 쌍은 하나임")
    void 읍면동_행만_법정동으로_풀리고_리_행이_있어도_쌍은_하나임() {
        // given
        RegionService service = serviceOf(
                "1100000000,서울특별시,,,",
                "1111000000,서울특별시,종로구,,",
                "1111010100,서울특별시,종로구,청운동,",
                "1111010100,서울특별시,종로구,청운동,1리");

        // when & then
        assertThat(service.legalDongsByName("청운동")).containsExactly(new LegalDong("11110", "청운동"));
        assertThat(service.legalDongsByName("종로구")).isEmpty();
    }

    @Test
    @DisplayName("시군구명 앞부분 2글자 이상이면 이름이 그 단어로 시작하는 시군구 코드를 반환함")
    void 시군구명_앞부분_2글자_이상이면_이름이_그_단어로_시작하는_시군구_코드를_반환함() {
        // given
        RegionService service = realService();

        // when & then
        assertThat(service.sigunguCodesByPrefix("은평")).containsExactly("11380");
        assertThat(service.sigunguCodesByPrefix("강서")).containsExactlyInAnyOrder("11500", "26440");
        assertThat(service.sigunguCodesByPrefix("고성")).containsExactlyInAnyOrder("48820", "51820");
        assertThat(service.sigunguCodesByPrefix("수원")).containsExactlyInAnyOrder("41111", "41113", "41115", "41117");
    }

    @Test
    @DisplayName("시군구명 앞부분이 1글자이면 접두 일치를 하지 않음")
    void 시군구명_앞부분이_1글자이면_접두_일치를_하지_않음() {
        // given
        RegionService service = realService();

        // when & then
        assertThat(service.sigunguCodesByPrefix("중")).isEmpty();
        assertThat(service.sigunguCodesByPrefix("은")).isEmpty();
    }

    @Test
    @DisplayName("시군구명은 전체가 일치할 때만 정확 일치로 반환함")
    void 시군구명은_전체가_일치할_때만_정확_일치로_반환함() {
        // given
        RegionService service = serviceOf("1114000000,서울특별시,중구,,", "2611000000,부산광역시,중구난방군,,");

        // when & then
        assertThat(service.sigunguCodesByName("중구")).containsExactly("11140");
        assertThat(service.sigunguCodesByName("중구난")).isEmpty();
        assertThat(service.sigunguCodesByPrefix("중구난")).containsExactly("26110");
    }

    @Test
    @DisplayName("읍면동명 앞부분 2글자 이상이면 이름이 그 단어로 시작하는 법정동을 반환함")
    void 읍면동명_앞부분_2글자_이상이면_이름이_그_단어로_시작하는_법정동을_반환함() {
        // given
        RegionService service = realService();

        // when
        List<LegalDong> legalDongs = service.legalDongsByPrefix("당산");

        // then
        assertThat(legalDongs)
                .contains(new LegalDong("11560", "당산동"), new LegalDong("11560", "당산동1가"))
                .allMatch(legalDong -> legalDong.name().startsWith("당산"))
                .doesNotHaveDuplicates();
        assertThat(service.legalDongsByPrefix("당")).isEmpty();
    }

    @Test
    @DisplayName("시군구 코드와 법정동명으로 법정동코드 뒤 5자리를 찾고 사전에 없으면 empty임")
    void 시군구_코드와_법정동명으로_법정동코드_뒤_5자리를_찾고_사전에_없으면_empty임() {
        RegionService service = realService();

        assertThat(service.legalDongCode("11140", "만리동1가")).contains("17300");
        assertThat(service.legalDongCode("41360", "화도읍 묵현리")).contains("25622");
        assertThat(service.legalDongCode("11140", "없는동")).isEmpty();
    }

    @Test
    @DisplayName("읍면동명은 전체가 일치할 때만 정확 일치로 반환함")
    void 읍면동명은_전체가_일치할_때만_정확_일치로_반환함() {
        // given
        RegionService service = realService();

        // when
        List<LegalDong> exact = service.legalDongsByName("목동");
        List<LegalDong> prefix = service.legalDongsByPrefix("목동동");

        // then
        assertThat(exact)
                .containsExactlyInAnyOrder(
                        new LegalDong("11470", "목동"),
                        new LegalDong("30140", "목동"),
                        new LegalDong("41597", "목동"),
                        new LegalDong("41610", "목동"));
        assertThat(prefix).containsExactly(new LegalDong("41480", "목동동"));
    }
}
