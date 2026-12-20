package kr.jipsee.batch.law.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import kr.jipsee.batch.law.LawProperties;
import kr.jipsee.batch.law.LawProperties.LawTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.ResponseCreator;

class LawApiClientTest {

    private static final String LAW_ID = "001248";

    private FakeLawApi fakeApi;
    private AtomicInteger calls;
    private LawApiClient client;

    @BeforeEach
    void setUp() {
        fakeApi = new FakeLawApi();
        calls = new AtomicInteger();
        LawProperties properties = new LawProperties(
                new LawProperties.Api("test-oc", FakeLawApi.BASE_URL, Duration.ofSeconds(5), Duration.ofSeconds(30)),
                List.of(new LawTarget(LAW_ID, null, null)));
        client = new LawApiClient(fakeApi.restClient(), LawApiClient.retryTemplate(Duration.ofMillis(1)), properties);
    }

    private Throwable fetchRespondedWith(ResponseCreator response) {
        fakeApi.respond(call -> {
            calls.incrementAndGet();
            return response;
        });

        return catchThrowable(() -> client.fetch(LAW_ID));
    }

    @Test
    @DisplayName("승인받지 않은 OC 오류 응답은 재시도 없이 실패함")
    void 승인받지_않은_OC_오류_응답은_재시도_없이_실패함() {
        Throwable thrown = fetchRespondedWith(FakeLawApi.unapprovedOc());

        assertThat(thrown).isInstanceOf(LawApiException.class).isNotInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("법령 없음 응답은 재시도 없이 실패함")
    void 법령_없음_응답은_재시도_없이_실패함() {
        Throwable thrown = fetchRespondedWith(FakeLawApi.lawNotFound());

        assertThat(thrown).isInstanceOf(LawApiException.class).isNotInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("HTTP 4xx 응답은 재시도 없이 실패함")
    void HTTP_4xx_응답은_재시도_없이_실패함() {
        Throwable thrown = fetchRespondedWith(FakeLawApi.badRequest());

        assertThat(thrown).isInstanceOf(LawApiException.class).isNotInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("형식이 깨진 XML 응답은 재시도 없이 실패함")
    void 형식이_깨진_XML_응답은_재시도_없이_실패함() {
        Throwable thrown =
                fetchRespondedWith(FakeLawApi.xml("<?xml version=\"1.0\"?><법령 법령키=\"0012482025100121065\"><기본정보>"));

        assertThat(thrown).isInstanceOf(LawApiException.class).isNotInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("알 수 없는 루트 요소 응답은 재시도 없이 실패함")
    void 알_수_없는_루트_요소_응답은_재시도_없이_실패함() {
        Throwable thrown = fetchRespondedWith(FakeLawApi.xml("<?xml version=\"1.0\"?><Unknown><a>b</a></Unknown>"));

        assertThat(thrown).isInstanceOf(LawApiException.class).isNotInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("HTML 본문 응답은 3회 재시도 뒤 실패함")
    void HTML_본문_응답은_3회_재시도_뒤_실패함() {
        Throwable thrown = fetchRespondedWith(FakeLawApi.htmlPage());

        assertThat(thrown).isInstanceOf(LawApiTransientException.class);
        assertThat(calls).hasValue(4);
    }

    @Test
    @DisplayName("정상 응답은 승인받은 OC와 법령 ID로 호출해 법령 문서로 반환함")
    void 정상_응답은_승인받은_OC와_법령_ID로_호출해_법령_문서로_반환함() {
        AtomicReference<FakeLawApi.Call> sent = new AtomicReference<>();
        fakeApi.respond(call -> {
            sent.set(call);
            return null;
        });

        var document = client.fetch(LAW_ID);

        assertThat(sent.get()).isEqualTo(new FakeLawApi.Call("test-oc", LAW_ID));
        assertThat(document.lawId()).isEqualTo(LAW_ID);
        assertThat(document.lawKey()).isEqualTo(FakeLawApi.lawKey(LAW_ID));
        assertThat(document.articles()).isNotEmpty();
    }
}
