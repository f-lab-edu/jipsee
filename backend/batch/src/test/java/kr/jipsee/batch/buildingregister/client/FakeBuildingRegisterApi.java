package kr.jipsee.batch.buildingregister.client;

import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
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

public class FakeBuildingRegisterApi {

    public record Call(String sigunguCd, String bjdongCd, int pageNo) {}

    private final RestClient restClient;
    private final List<URI> requests = new CopyOnWriteArrayList<>();
    private volatile Function<Call, ResponseCreator> rule = call -> null;

    public FakeBuildingRegisterApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(ExpectedCount.manyTimes(), request -> {})
                .andRespond(request -> response(request.getURI()).createResponse(request));
        this.restClient = PublicDataApiClient.restClient(builder, "http://localhost/1613000");
    }

    public void reset() {
        rule = call -> null;
        requests.clear();
    }

    public void respond(Function<Call, ResponseCreator> rule) {
        this.rule = rule;
    }

    public List<URI> requests() {
        return requests;
    }

    public ResponseCreator page(Call call, int totalCount, int itemCount) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < itemCount; i++) {
            items.add(item(call, i));
        }
        String itemsJson = items.isEmpty() ? "\"\"" : "{\"item\":[" + String.join(",", items) + "]}";
        String body = "{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":" + itemsJson
                + ",\"totalCount\":" + totalCount + "}}}";

        return withSuccess(body, MediaType.APPLICATION_JSON);
    }

    public static ResponseCreator quotaExceeded() {
        return withSuccess(
                "{\"OpenAPI_ServiceResponse\":{\"cmmMsgHeader\":{\"returnReasonCode\":\"22\"}}}",
                MediaType.APPLICATION_JSON);
    }

    public static ResponseCreator serviceTimeout() {
        return withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .body("SERVICETIMEOUT_ERROR")
                .contentType(MediaType.TEXT_PLAIN);
    }

    public static ResponseCreator emptyBody() {
        return withSuccess("", MediaType.APPLICATION_JSON);
    }

    public RestClient restClient() {
        return restClient;
    }

    private ResponseCreator response(URI uri) {
        requests.add(uri);
        var query = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        Call call = new Call(
                query.getFirst("sigunguCd"), query.getFirst("bjdongCd"), Integer.parseInt(query.getFirst("pageNo")));
        ResponseCreator scripted = rule.apply(call);

        return scripted != null ? scripted : page(call, 1, 1);
    }

    private String item(Call call, int index) {
        long key = Long.parseLong(call.sigunguCd() + call.bjdongCd()) * 10_000 + call.pageNo() * 100L + index;

        return "{\"sigunguCd\":\"" + call.sigunguCd() + "\",\"bjdongCd\":\"" + call.bjdongCd()
                + "\",\"platGbCd\":\"0\",\"bun\":\"" + String.format("%04d", 12 + index)
                + "\",\"ji\":\"0003\",\"mgmBldrgstPk\":" + key
                + ",\"bldNm\":\"초원빌라\",\"dongNm\":\" \",\"etcPurps\":\"다세대주택\""
                + ",\"strctCdNm\":\"철근콘크리트구조\",\"useAprDay\":\"20150101\",\"hhldCnt\":12"
                + ",\"grndFlrCnt\":5,\"ugrndFlrCnt\":0,\"rideUseElvtCnt\":1,\"indrAutoUtcnt\":8"
                + ",\"totArea\":123.45,\"rserthqkDsgnApplyYn\":\"1\"}";
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {

        @Bean
        FakeBuildingRegisterApi fakeBuildingRegisterApi() {
            return new FakeBuildingRegisterApi();
        }

        @Bean
        @Primary
        RestClient fakePublicDataRestClient(FakeBuildingRegisterApi fakeBuildingRegisterApi) {
            return fakeBuildingRegisterApi.restClient();
        }

        @Bean
        @Primary
        RetryTemplate fakePublicDataRetryTemplate() {
            return PublicDataApiClient.retryTemplate(Duration.ofMillis(1));
        }
    }
}
