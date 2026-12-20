package kr.jipsee.batch.law.client;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import kr.jipsee.batch.law.LawProperties;
import kr.jipsee.batch.law.LawProperties.LawTarget;
import kr.jipsee.law.dto.LawDocument;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class LawApiClient {
    private static final String URI_TEMPLATE = "/lawService.do?OC={oc}&target=eflaw&type=XML&ID={id}";

    private final RestClient restClient;
    private final RetryTemplate retryTemplate;
    private final LawProperties properties;

    public LawApiClient(
            @Qualifier("lawRestClient") RestClient lawRestClient,
            @Qualifier("lawRetryTemplate") RetryTemplate lawRetryTemplate,
            LawProperties properties) {
        this.restClient = lawRestClient;
        this.retryTemplate = lawRetryTemplate;
        this.properties = properties;
    }

    public static RetryTemplate retryTemplate(Duration retryDelay) {
        return new RetryTemplate(RetryPolicy.builder()
                .maxRetries(3)
                .delay(retryDelay)
                .multiplier(2.0)
                .maxDelay(Duration.ofSeconds(10))
                .includes(LawApiTransientException.class)
                .build());
    }

    public LawDocument fetch(String lawId) {
        LawTarget target = properties.targets().stream()
                .filter(candidate -> candidate.id().equals(lawId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("대상이 아닌 법령 ID: " + lawId));

        return retryTemplate.invoke(() -> fetchOnce(target));
    }

    private LawDocument fetchOnce(LawTarget target) {
        Response response = request(target.id());

        if (response.status().is5xxServerError()) {
            throw new LawApiTransientException("서버 오류(" + response.status() + "): 법령 ID " + target.id());
        }

        if (!response.status().is2xxSuccessful()) {
            throw new LawApiException("HTTP " + response.status() + ": 법령 ID " + target.id());
        }

        String body = response.body().strip();

        if (!body.startsWith("<") || isHtml(body)) {
            throw new LawApiTransientException("XML이 아닌 응답: 법령 ID " + target.id());
        }

        return LawXmlParser.parse(body, target);
    }

    private Response request(String lawId) {
        try {
            return restClient
                    .get()
                    .uri(URI_TEMPLATE, properties.api().oc(), lawId)
                    .exchange((req, res) -> new Response(
                            res.getStatusCode(), new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8)));
        } catch (ResourceAccessException e) {
            throw new LawApiTransientException("API 연결 실패(" + e.getClass().getSimpleName() + "): 법령 ID " + lawId);
        } catch (RuntimeException e) {
            throw new LawApiException("API 호출 실패(" + e.getClass().getSimpleName() + "): 법령 ID " + lawId);
        }
    }

    private static boolean isHtml(String body) {
        String head = body.substring(0, Math.min(body.length(), 20)).toLowerCase(Locale.ROOT);
        return head.startsWith("<!doctype html") || head.startsWith("<html");
    }

    private record Response(HttpStatusCode status, String body) {}
}
