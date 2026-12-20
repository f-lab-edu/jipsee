package kr.jipsee.api.config;

import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@TestConfiguration(proxyBeanMethods = false)
class SentryTestConfiguration {

    @Bean
    RecordingTransportFactory recordingTransportFactory() {
        return new RecordingTransportFactory();
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/sentry/ok")
        String ok() {
            return "ok";
        }

        @GetMapping("/test/sentry/throw")
        String failGet() {
            throw new IllegalStateException("처리하지 않은 예외");
        }

        @GetMapping("/test/sentry/business")
        String failBusiness() {
            throw new BusinessException(ErrorCode.BUILDING_NOT_FOUND);
        }

        @PostMapping(value = "/test/sentry/throw", consumes = MediaType.APPLICATION_JSON_VALUE)
        String failPost(@RequestBody String body) {
            throw new IllegalStateException("처리하지 않은 예외");
        }
    }
}
