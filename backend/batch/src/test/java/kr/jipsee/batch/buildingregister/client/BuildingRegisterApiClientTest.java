package kr.jipsee.batch.buildingregister.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.math.BigDecimal;
import java.time.Duration;
import kr.jipsee.batch.publicdata.PublicDataApiClient;
import kr.jipsee.batch.publicdata.PublicDataApiTransientException;
import kr.jipsee.batch.publicdata.PublicDataPage;
import kr.jipsee.batch.publicdata.PublicDataProperties;
import kr.jipsee.batch.publicdata.PublicDataQuotaExceededException;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class BuildingRegisterApiClientTest {

    private static final String ENCODED_KEY = "abc%2Bdef%3D%3D";

    private FakeBuildingRegisterApi api;
    private BuildingRegisterApiClient client;

    @BeforeEach
    void setUp() {
        api = new FakeBuildingRegisterApi();
        client = new BuildingRegisterApiClient(
                api.restClient(),
                PublicDataApiClient.retryTemplate(Duration.ofMillis(1)),
                JsonMapper.builder().build(),
                new PublicDataProperties(new PublicDataProperties.Api("http://localhost/1613000", ENCODED_KEY)));
    }

    @Test
    @DisplayName("응답 항목을 건축물대장 행으로 바꾸고 공백 한 자는 null로 바꿈")
    void 응답_항목을_건축물대장_행으로_바꾸고_공백_한_자는_null로_바꿈() {
        PublicDataPage<BuildingRegisterRow> page = client.fetchPage("11140", "17300", 1);

        assertThat(page.totalCount()).isEqualTo(1);
        assertThat(page.items())
                .containsExactly(new BuildingRegisterRow(
                        "1114017300" + "0100",
                        "11140",
                        "17300",
                        "0",
                        "0012",
                        "0003",
                        "초원빌라",
                        null,
                        "다세대주택",
                        "철근콘크리트구조",
                        "20150101",
                        12,
                        5,
                        0,
                        1,
                        8,
                        new BigDecimal("123.45"),
                        "1"));
    }

    @Test
    @DisplayName("서비스 키를 다시 인코딩하지 않고 질의 문자열에 그대로 넣음")
    void 서비스_키를_다시_인코딩하지_않고_질의_문자열에_그대로_넣음() {
        client.fetchPage("11140", "17300", 2);

        assertThat(api.requests()).hasSize(1);
        assertThat(api.requests().get(0).getRawQuery())
                .isEqualTo(
                        "serviceKey=abc%2Bdef%3D%3D&sigunguCd=11140&bjdongCd=17300&pageNo=2&numOfRows=100&_type=json");
    }

    @Test
    @DisplayName("HTTP 503과 본문 없는 HTTP 200은 재시도하고 다음 응답으로 이어감")
    void HTTP_503과_본문_없는_HTTP_200은_재시도하고_다음_응답으로_이어감() {
        int[] attempts = {0};
        api.respond(call -> switch (attempts[0]++) {
            case 0 -> FakeBuildingRegisterApi.serviceTimeout();
            case 1 -> FakeBuildingRegisterApi.emptyBody();
            default -> null;
        });

        PublicDataPage<BuildingRegisterRow> page = client.fetchPage("11140", "17300", 1);

        assertThat(page.items()).hasSize(1);
        assertThat(api.requests()).hasSize(3);
    }

    @Test
    @DisplayName("본문 없는 응답이 계속되면 성공으로 처리하지 않고 재시도 횟수를 채운 뒤 예외를 던짐")
    void 본문_없는_응답이_계속되면_성공으로_처리하지_않고_재시도_횟수를_채운_뒤_예외를_던짐() {
        api.respond(call -> FakeBuildingRegisterApi.emptyBody());

        Throwable thrown = catchThrowable(() -> client.fetchPage("11140", "17300", 1));

        assertThat(thrown).isInstanceOf(PublicDataApiTransientException.class);
        assertThat(api.requests()).hasSize(4);
    }

    @Test
    @DisplayName("호출 한도 초과 응답은 재시도 없이 PublicDataQuotaExceededException으로 전달함")
    void 호출_한도_초과_응답은_재시도_없이_PublicDataQuotaExceededException으로_전달함() {
        api.respond(call -> FakeBuildingRegisterApi.quotaExceeded());

        Throwable thrown = catchThrowable(() -> client.fetchPage("11140", "17300", 1));

        assertThat(thrown).isInstanceOf(PublicDataQuotaExceededException.class);
        assertThat(api.requests()).hasSize(1);
    }
}
