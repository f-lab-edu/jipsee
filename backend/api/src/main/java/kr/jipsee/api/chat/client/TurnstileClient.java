package kr.jipsee.api.chat.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Set;
import kr.jipsee.api.chat.config.TurnstileProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class TurnstileClient {

    private static final String SITEVERIFY_URI = "/turnstile/v0/siteverify";
    private static final Set<String> TOKEN_ERROR_CODES =
            Set.of("missing-input-response", "invalid-input-response", "timeout-or-duplicate");

    private final RestClient restClient;
    private final TurnstileProperties properties;

    public TurnstileClient(@Qualifier("turnstileRestClient") RestClient restClient, TurnstileProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public TurnstileResult verify(String token) {
        if (token == null || token.isBlank()) {
            return TurnstileResult.REJECTED;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", properties.secretKey());
        form.add("response", token);

        try {
            SiteverifyResponse response = restClient
                    .post()
                    .uri(SITEVERIFY_URI)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(SiteverifyResponse.class);
            if (response == null) {
                log.warn("Turnstile 확인 응답 본문 없음");
                return TurnstileResult.UNAVAILABLE;
            }
            if (response.success()) {
                return TurnstileResult.PASSED;
            }
            return failureOf(response);
        } catch (HttpClientErrorException exception) {
            log.warn("Turnstile 확인 호출 4xx 응답: {}", exception.getStatusCode().value());
            return failureOf(exception);
        } catch (HttpServerErrorException exception) {
            log.warn("Turnstile 확인 호출 5xx 응답: {}", exception.getStatusCode().value());
            return TurnstileResult.UNAVAILABLE;
        } catch (RestClientException exception) {
            Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
            log.warn("Turnstile 확인 호출 실패: {}", cause.getClass().getSimpleName());
            return TurnstileResult.UNAVAILABLE;
        }
    }

    private TurnstileResult failureOf(HttpClientErrorException exception) {
        try {
            SiteverifyResponse response = exception.getResponseBodyAs(SiteverifyResponse.class);
            return response == null ? TurnstileResult.UNAVAILABLE : failureOf(response);
        } catch (RestClientException conversionFailure) {
            return TurnstileResult.UNAVAILABLE;
        }
    }

    private TurnstileResult failureOf(SiteverifyResponse response) {
        if (!response.errorCodes().isEmpty() && TOKEN_ERROR_CODES.containsAll(response.errorCodes())) {
            return TurnstileResult.REJECTED;
        }
        log.warn("Turnstile 확인 서버 측 오류 코드: {}", response.errorCodes());
        return TurnstileResult.UNAVAILABLE;
    }

    private record SiteverifyResponse(
            boolean success, @JsonProperty("error-codes") List<String> errorCodes) {

        SiteverifyResponse {
            errorCodes = errorCodes == null ? List.of() : errorCodes;
        }
    }
}
