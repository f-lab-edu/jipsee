package kr.jipsee.batch.law.client;

import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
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

public class FakeLawApi {
    public static final String BASE_URL = "https://www.law.go.kr/DRF";
    public static final String CIVIL_ACT_ID = "001706";
    public static final String EFFECTIVE_DATE = "20260102";

    public record Call(String oc, String lawId) {}

    private final RestClient restClient;
    private volatile Function<Call, ResponseCreator> rule = call -> null;

    public FakeLawApi() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(ExpectedCount.manyTimes(), request -> {}).andRespond(request -> {
            var query = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
            Call call = new Call(query.getFirst("OC"), query.getFirst("ID"));
            ResponseCreator scripted = rule.apply(call);

            return (scripted != null ? scripted : lawResponse(call.lawId())).createResponse(request);
        });
        this.restClient = builder.build();
    }

    public void reset() {
        rule = call -> null;
    }

    public void respond(Function<Call, ResponseCreator> rule) {
        this.rule = rule;
    }

    public RestClient restClient() {
        return restClient;
    }

    public static ResponseCreator lawResponse(String lawId) {
        return xml(body(lawId, lawKey(lawId), defaultArticles(lawId)));
    }

    public static ResponseCreator xml(String body) {
        return withSuccess(body, MediaType.TEXT_XML);
    }

    public static ResponseCreator unapprovedOc() {
        return xml("<?xml version=\"1.0\" encoding=\"UTF-8\"?><Response><result>사용자 정보 검증에 실패하였습니다.</result>"
                + "<msg>OPEN API 호출 시 사용자 검증을 위하여 정확한 서버장비의 IP주소 및 도메인주소를 등록해 주세요.</msg></Response>");
    }

    public static ResponseCreator lawNotFound() {
        return xml("<?xml version=\"1.0\" encoding=\"utf-8\"?><Law>일치하는 법령이 없습니다.  법령명을 확인하여 주십시오.</Law>");
    }

    public static ResponseCreator htmlPage() {
        return withSuccess("<!DOCTYPE html><html><body>오류</body></html>", MediaType.TEXT_HTML);
    }

    public static ResponseCreator badRequest() {
        return withStatus(HttpStatus.BAD_REQUEST);
    }

    public static String lawKey(String lawId) {
        return lawId + "20251001" + "21065";
    }

    public static String body(String lawId, String lawKey, String articles) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?><법령 법령키=\"" + lawKey + "\"><기본정보><법령ID>" + lawId
                + "</법령ID><법령명_한글><![CDATA[테스트법령 " + lawId + "]]></법령명_한글><시행일자>" + EFFECTIVE_DATE
                + "</시행일자></기본정보><조문>" + articles + "</조문><부칙><부칙단위><부칙내용><![CDATA[부칙]]></부칙내용></부칙단위></부칙>"
                + "</법령>";
    }

    public static String article(int number, int branch, String kind, String title, String content, String children) {
        return "<조문단위 조문키=\"" + number + "\"><조문번호>" + number + "</조문번호>"
                + (branch > 0 ? "<조문가지번호>" + branch + "</조문가지번호>" : "")
                + "<조문여부>" + kind + "</조문여부><조문제목><![CDATA[" + title + "]]></조문제목>"
                + "<조문내용><![CDATA[" + content + "]]></조문내용>" + children + "</조문단위>";
    }

    public static String paragraph(String number, String content, String items) {
        return "<항><항번호><![CDATA[" + number + "]]></항번호><항내용><![CDATA[" + content + "]]></항내용>" + items + "</항>";
    }

    public static String item(String number, String content, String subItems) {
        return "<호><호번호><![CDATA[" + number + "]]></호번호><호내용><![CDATA[" + content + "]]></호내용>" + subItems + "</호>";
    }

    public static String subItem(String number, String content) {
        return "<목><목번호><![CDATA[" + number + "]]></목번호><목내용><![CDATA[" + content + "\n]]></목내용></목>";
    }

    private static String defaultArticles(String lawId) {
        if (CIVIL_ACT_ID.equals(lawId)) {
            List<String> articles = new ArrayList<>();
            articles.add(article(616, 0, "조문", "마지막 앞 조문", "제616조 앞 절", ""));
            articles.add(article(618, 0, "전문", "", "제7절 임대차", ""));
            for (int number = 618; number <= 654; number++) {
                articles.add(
                        number == 651
                                ? article(number, 0, "조문", "", "제651조 삭제 <2016.1.6>", "")
                                : article(number, 0, "조문", "조문 " + number, "제" + number + "조(조문 " + number + ")", ""));
            }
            articles.add(article(655, 0, "전문", "", "제8절 고용", ""));
            articles.add(article(655, 0, "조문", "고용", "제655조(고용)", ""));
            return String.join("", articles);
        }

        return article(1, 0, "전문", "", "제1장 총칙", "")
                + article(1, 0, "조문", "목적", "제1조(목적) 이 법은 목적을 정한다.", "")
                + article(
                        2,
                        0,
                        "조문",
                        "정의",
                        "제2조(정의)",
                        paragraph("①", "① 정의 첫째 항 <개정 2013.8.13>", item("1.", "1. 호 하나", subItem("가.", "가. 목 하나"))))
                + article(2, 2, "조문", "가지", "제2조의2(가지)", "");
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {

        @Bean
        FakeLawApi fakeLawApi() {
            return new FakeLawApi();
        }

        @Bean
        @Primary
        @Qualifier("lawRestClient")
        RestClient fakeLawRestClient(FakeLawApi fakeLawApi) {
            return fakeLawApi.restClient();
        }

        @Bean
        @Primary
        @Qualifier("lawRetryTemplate")
        RetryTemplate fakeLawRetryTemplate() {
            return LawApiClient.retryTemplate(Duration.ofMillis(1));
        }
    }
}
