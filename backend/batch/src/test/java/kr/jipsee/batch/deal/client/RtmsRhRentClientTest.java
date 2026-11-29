package kr.jipsee.batch.deal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import kr.jipsee.batch.publicdata.PublicDataApiClient;
import kr.jipsee.batch.publicdata.PublicDataApiException;
import kr.jipsee.batch.publicdata.PublicDataPage;
import kr.jipsee.batch.publicdata.PublicDataProperties;
import kr.jipsee.deal.dto.RentDealRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class RtmsRhRentClientTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final YearMonth OCTOBER = YearMonth.of(2025, 10);

    private MockRestServiceServer server;
    private RtmsRhRentClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RtmsRhRentClient(
                PublicDataApiClient.restClient(builder, "http://localhost/1613000"),
                PublicDataApiClient.retryTemplate(Duration.ofMillis(1)),
                JSON,
                new PublicDataProperties(new PublicDataProperties.Api("http://localhost/1613000", "test-key")));
    }

    /** 거래 JSON들을 담은 정상 응답 본문 */
    private static String pageBody(String... items) {
        return "{\"response\":{\"header\":{\"resultCode\":\"000\"},\"body\":{\"items\":{\"item\":["
                + String.join(",", items) + "]},\"totalCount\":" + items.length + "}}}";
    }

    private void respondWith(String... items) {
        server.expect(request -> {}).andRespond(withSuccess(pageBody(items), MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("전월세 응답을 rent_deal 컬럼에 맞는 행으로 바꾸고 값이 없는 필드는 null로 둠")
    void 전월세_응답을_rent_deal_컬럼에_맞는_행으로_바꾸고_값이_없는_필드는_null로_둠() {
        // given
        String plain = """
                {"buildYear":2004,"contractTerm":" ","contractType":" ","dealDay":25,"dealMonth":10,"dealYear":2025,
                 "deposit":"31,000","excluUseAr":69.99,"floor":4,"houseType":"다세대","jibun":"130-69",
                 "mhouseNm":"광명빌라트","monthlyRent":0,"preDeposit":" ","preMonthlyRent":" ","sggCd":11110,
                 "umdNm":"동숭동","useRRRight":" "}""";
        String renewed = """
                {"buildYear":2019,"contractTerm":"26.10~28.09","contractType":"갱신","dealDay":17,"dealMonth":10,
                 "dealYear":2025,"deposit":"4,406","excluUseAr":17.14,"floor":8,"houseType":"다세대","jibun":"193-1",
                 "mhouseNm":"주함해븐타워(2동)","monthlyRent":17,"preDeposit":66,"preMonthlyRent":38,"sggCd":11110,
                 "umdNm":"연지동","useRRRight":" "}""";
        respondWith(plain, renewed);

        // when
        PublicDataPage<RentDealRow> page = client.fetch("11110", OCTOBER, 1);

        // then
        assertThat(page.resultCode()).isEqualTo("000");
        assertThat(page.totalCount()).isEqualTo(2);
        assertThat(page.items())
                .containsExactly(
                        new RentDealRow(
                                "11110",
                                "동숭동",
                                "130-69",
                                "광명빌라트",
                                2004,
                                new BigDecimal("69.99"),
                                4,
                                LocalDate.of(2025, 10, 25),
                                31000,
                                0,
                                null,
                                null,
                                null,
                                null,
                                null),
                        new RentDealRow(
                                "11110",
                                "연지동",
                                "193-1",
                                "주함해븐타워(2동)",
                                2019,
                                new BigDecimal("17.14"),
                                8,
                                LocalDate.of(2025, 10, 17),
                                4406,
                                17,
                                66,
                                38,
                                "26.10~28.09",
                                "갱신",
                                null));
    }

    @Test
    @DisplayName("숫자로 온 지번과 건물명, 콤마가 있는 월세도 행으로 바꿈")
    void 숫자로_온_지번과_건물명_콤마가_있는_월세도_행으로_바꿈() {
        // given
        respondWith("""
                {"buildYear":1990,"contractTerm":" ","contractType":" ","dealDay":3,"dealMonth":10,"dealYear":2025,
                 "deposit":5000,"excluUseAr":64,"floor":-1,"jibun":130,"mhouseNm":12,"monthlyRent":"1,070",
                 "preDeposit":" ","preMonthlyRent":" ","sggCd":11110,"umdNm":"동숭동","useRRRight":" "}""");

        // when
        RentDealRow row = client.fetch("11110", OCTOBER, 1).items().getFirst();

        // then
        assertThat(row.lotNumber()).isEqualTo("130");
        assertThat(row.houseName()).isEqualTo("12");
        assertThat(row.monthlyRent()).isEqualTo(1070);
        assertThat(row.deposit()).isEqualTo(5000);
        assertThat(row.floor()).isEqualTo(-1);
        assertThat(row.exclusiveArea()).isEqualByComparingTo("64");
    }

    @Test
    @DisplayName("지번이 빈 값이면 지번을 null로 담음")
    void 지번이_빈_값이면_지번을_null로_담음() {
        // given
        respondWith("""
                {"dealDay":3,"dealMonth":10,"dealYear":2025,"deposit":5000,"excluUseAr":64,"jibun":" ",
                 "monthlyRent":0,"sggCd":11110,"umdNm":"동숭동"}""");

        // when
        RentDealRow row = client.fetch("11110", OCTOBER, 1).items().getFirst();

        // then
        assertThat(row.lotNumber()).isNull();
        assertThat(row.deposit()).isEqualTo(5000);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"umdNm", "excluUseAr", "deposit", "monthlyRent"})
    @DisplayName("NOT NULL 컬럼에 해당하는 필드가 없으면 PublicDataApiException을 던짐")
    void NOT_NULL_컬럼에_해당하는_필드가_없으면_PublicDataApiException을_던짐(String missingField) {
        // given
        String item = """
                {"dealDay":3,"dealMonth":10,"dealYear":2025,"deposit":5000,"excluUseAr":64,"jibun":130,
                 "monthlyRent":0,"sggCd":11110,"umdNm":"동숭동"}""";
        ObjectNode node = (ObjectNode) JSON.readTree(item);
        node.remove(missingField);
        respondWith(node.toString());

        // when
        Throwable thrown = catchThrowable(() -> client.fetch("11110", OCTOBER, 1));

        // then
        assertThat(thrown).isInstanceOf(PublicDataApiException.class);
    }

    @Test
    @DisplayName("정수로 읽을 수 없는 금액이면 PublicDataApiException을 던짐")
    void 정수로_읽을_수_없는_금액이면_PublicDataApiException을_던짐() {
        // given
        respondWith("""
                {"dealDay":3,"dealMonth":10,"dealYear":2025,"deposit":"abc","excluUseAr":64,"jibun":130,
                 "monthlyRent":0,"sggCd":11110,"umdNm":"동숭동"}""");

        // when
        Throwable thrown = catchThrowable(() -> client.fetch("11110", OCTOBER, 1));

        // then
        assertThat(thrown).isInstanceOf(PublicDataApiException.class);
    }

    @Test
    @DisplayName("응답 행의 계약 월이 요청과 다르면 PublicDataApiException을 던짐")
    void 응답_행의_계약_월이_요청과_다르면_PublicDataApiException을_던짐() {
        // given
        String otherMonth = """
                {"dealDay":3,"dealMonth":9,"dealYear":2025,"deposit":5000,"excluUseAr":64,"jibun":130,"monthlyRent":0,
                 "sggCd":11110,"umdNm":"동숭동"}""";
        respondWith(otherMonth);

        // when
        Throwable thrown = catchThrowable(() -> client.fetch("11110", OCTOBER, 1));

        // then
        assertThat(thrown).isInstanceOf(PublicDataApiException.class).hasMessageContaining("2025-09");
    }

    @Test
    @DisplayName("응답 행의 시군구가 요청과 다르면 PublicDataApiException을 던짐")
    void 응답_행의_시군구가_요청과_다르면_PublicDataApiException을_던짐() {
        // given
        String otherSigungu = """
                {"dealDay":3,"dealMonth":10,"dealYear":2025,"deposit":5000,"excluUseAr":64,"jibun":130,"monthlyRent":0,
                 "sggCd":11140,"umdNm":"공덕동"}""";
        respondWith(otherSigungu);

        // when
        Throwable thrown = catchThrowable(() -> client.fetch("11110", OCTOBER, 1));

        // then
        assertThat(thrown).isInstanceOf(PublicDataApiException.class).hasMessageContaining("11140");
    }
}
