package kr.jipsee.batch.deal.client;

import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import kr.jipsee.batch.publicdata.PublicDataApiClient;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 공공데이터 거래 API 서버를 흉내 내는 테스트용 응답기.
 * - 기본 응답은 요청한 시군구와 계약 월의 거래 1건이고, 금액은 {@link #amount}
 * - {@link #respond}로 요청마다 다른 응답(오류, 불완전한 응답 등)을 지정
 */
public class FakeRtmsApi {

    public enum Kind {
        RENT,
        SALE
    }

    /** 클라이언트가 보낸 요청 하나 */
    public record Call(Kind kind, String sigunguCode, YearMonth dealMonth, int pageNo) {}

    private static final int DEFAULT_AMOUNT = 1000;

    private final RestClient restClient;
    private volatile Function<Call, ResponseCreator> rule = call -> null;
    private volatile int amount = DEFAULT_AMOUNT;

    public FakeRtmsApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(ExpectedCount.manyTimes(), request -> {})
                .andRespond(request -> response(request.getURI()).createResponse(request));
        this.restClient = PublicDataApiClient.restClient(builder, "http://localhost/1613000");
    }

    /** 규칙과 금액을 처음 상태로 되돌림 */
    public void reset() {
        rule = call -> null;
        amount = DEFAULT_AMOUNT;
    }

    /** 응답 금액(전월세 보증금, 매매 거래금액)을 지정 */
    public void amount(int amount) {
        this.amount = amount;
    }

    /** 요청마다 응답을 고르는 규칙을 지정. null을 반환하면 기본 응답 */
    public void respond(Function<Call, ResponseCreator> rule) {
        this.rule = rule;
    }

    /** 거래 totalCount건이라고 알리고 itemCount건을 담은 정상 응답 */
    public ResponseCreator page(Call call, int totalCount, int itemCount) {
        return page(call, "000", totalCount, itemCount);
    }

    /** resultCode를 지정한 응답 */
    public ResponseCreator page(Call call, String resultCode, int totalCount, int itemCount) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < itemCount; i++) {
            items.add(item(call));
        }
        String itemsJson = items.isEmpty() ? "\"\"" : "{\"item\":[" + String.join(",", items) + "]}";
        String body = "{\"response\":{\"header\":{\"resultCode\":\"" + resultCode + "\"},\"body\":{\"items\":"
                + itemsJson + ",\"totalCount\":" + totalCount + "}}}";

        return withSuccess(body, MediaType.APPLICATION_JSON);
    }

    /** 일일 호출 한도 초과(오류 22) 응답 */
    public static ResponseCreator quotaExceeded() {
        return withSuccess(
                "{\"OpenAPI_ServiceResponse\":{\"cmmMsgHeader\":{\"returnReasonCode\":\"22\"}}}",
                MediaType.APPLICATION_JSON);
    }

    /** 재시도하지 않는 4xx 응답 */
    public static ResponseCreator badRequest() {
        return withStatus(HttpStatus.BAD_REQUEST);
    }

    public RestClient restClient() {
        return restClient;
    }

    private ResponseCreator response(URI uri) {
        var query = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        Kind kind = uri.getPath().contains("RHRent") ? Kind.RENT : Kind.SALE;
        String dealYmd = query.getFirst("DEAL_YMD");
        Call call = new Call(
                kind,
                query.getFirst("LAWD_CD"),
                YearMonth.of(Integer.parseInt(dealYmd.substring(0, 4)), Integer.parseInt(dealYmd.substring(4))),
                Integer.parseInt(query.getFirst("pageNo")));
        ResponseCreator scripted = rule.apply(call);

        return scripted != null ? scripted : page(call, 1, 1);
    }

    private String item(Call call) {
        String common = "\"sggCd\":\"" + call.sigunguCode() + "\",\"dealYear\":"
                + call.dealMonth().getYear()
                + ",\"dealMonth\":" + call.dealMonth().getMonthValue() + ",\"dealDay\":1,\"excluUseAr\":69.99"
                + ",\"buildYear\":2004,\"floor\":4";

        if (call.kind() == Kind.RENT) {
            return "{" + common + ",\"umdNm\":\"동숭동\",\"jibun\":\"130-69\",\"deposit\":" + amount
                    + ",\"monthlyRent\":0}";
        }

        return "{" + common + ",\"umdNm\":\"이창동\",\"jibun\":\"745-5\",\"dealAmount\":" + amount + "}";
    }

    /** 테스트 컨텍스트의 공공데이터 호출을 {@link FakeRtmsApi}로 바꾸는 설정. 재시도 대기는 1ms */
    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {

        @Bean
        FakeRtmsApi fakeRtmsApi() {
            return new FakeRtmsApi();
        }

        @Bean
        @Primary
        RestClient fakePublicDataRestClient(FakeRtmsApi fakeRtmsApi) {
            return fakeRtmsApi.restClient();
        }

        @Bean
        @Primary
        RetryTemplate fakePublicDataRetryTemplate() {
            return PublicDataApiClient.retryTemplate(Duration.ofMillis(1));
        }
    }
}
