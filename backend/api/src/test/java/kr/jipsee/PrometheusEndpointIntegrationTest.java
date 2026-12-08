package kr.jipsee;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, RedisTestcontainersConfiguration.class})
class PrometheusEndpointIntegrationTest {

    @Autowired
    RestTestClient restTestClient;

    @LocalServerPort
    int serverPort;

    @LocalManagementPort
    int managementPort;

    @Test
    @DisplayName("관리 포트의 /actuator/prometheus는 200과 http 요청 지표를 반환함")
    void 관리_포트의_actuator_prometheus는_200과_http_요청_지표를_반환함() {
        // given
        restTestClient
                .get()
                .uri(URI.create("http://localhost:" + serverPort + "/no-such-path"))
                .exchange();

        // when
        var response = restTestClient
                .get()
                .uri(URI.create("http://localhost:" + managementPort + "/actuator/prometheus"))
                .exchange();

        // then
        response.expectStatus().isOk();
        String body = response.expectBody(String.class).returnResult().getResponseBody();
        assertThat(body).contains("application=\"jipsee\"").contains("http_server_requests_seconds_count");
    }

    @Test
    @DisplayName("관리 포트의 /actuator/health는 200을 반환함")
    void 관리_포트의_actuator_health는_200을_반환함() {
        // when
        var response = restTestClient
                .get()
                .uri(URI.create("http://localhost:" + managementPort + "/actuator/health"))
                .exchange();

        // then
        response.expectStatus().isOk();
    }

    @Test
    @DisplayName("API 포트의 /actuator 경로는 익명 요청이면 401을 반환함")
    void API_포트의_actuator_경로는_익명_요청이면_401을_반환함() {
        // when
        var prometheus = restTestClient
                .get()
                .uri(URI.create("http://localhost:" + serverPort + "/actuator/prometheus"))
                .exchange();
        var health = restTestClient
                .get()
                .uri(URI.create("http://localhost:" + serverPort + "/actuator/health"))
                .exchange();

        // then
        prometheus
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHENTICATED");
        health.expectStatus().isUnauthorized();
    }
}
