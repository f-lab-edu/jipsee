package kr.jipsee.api.chat.client;

import kr.jipsee.api.chat.config.TurnstileProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class TurnstileClient {

    private static final String SITEVERIFY_URI = "/turnstile/v0/siteverify";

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
            return response.success() ? TurnstileResult.PASSED : TurnstileResult.REJECTED;
        } catch (HttpClientErrorException exception) {
            return TurnstileResult.REJECTED;
        } catch (RestClientException exception) {
            log.warn("Turnstile 확인 호출 실패: {}", exception.getClass().getSimpleName());
            return TurnstileResult.UNAVAILABLE;
        }
    }

    private record SiteverifyResponse(boolean success) {}
}
