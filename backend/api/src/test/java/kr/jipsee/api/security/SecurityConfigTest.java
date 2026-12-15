package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.MediaType;

class SecurityConfigTest extends LoginIntegrationTestSupport {

    @Nested
    @DisplayName("공개 경로")
    class PublicPath {

        @Test
        @DisplayName("익명 요청도 데이터 출처 조회는 200을 반환함")
        void 익명_요청도_데이터_출처_조회는_200을_반환함() throws Exception {
            // when & then
            mockMvc.perform(get("/data-sources")).andExpect(status().isOk());
        }

        @Test
        @DisplayName("익명 요청도 2자 이상 키워드의 건물 검색은 200을 반환함")
        void 익명_요청도_2자_이상_키워드의_건물_검색은_200을_반환함() throws Exception {
            // when & then
            mockMvc.perform(get("/buildings").param("keyword", "역삼")).andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("그 밖의 경로")
    class OtherPath {

        @Test
        @DisplayName("익명으로 없는 경로를 요청하면 401 UNAUTHENTICATED를 반환함")
        void 익명으로_없는_경로를_요청하면_401_UNAUTHENTICATED를_반환함() throws Exception {
            // when & then
            mockMvc.perform(get("/no-such-path"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                    .andExpect(jsonPath("$.detail").value("로그인이 필요해요."));
        }
    }

    @Nested
    @DisplayName("세션 저장소 장애")
    class SessionStoreFailure {

        private final Cookie sessionCookie = new Cookie(
                SESSION_COOKIE, Base64.getEncoder().encodeToString("session-id".getBytes(StandardCharsets.UTF_8)));

        @ParameterizedTest
        @ValueSource(strings = {"/data-sources", "/buildings?keyword=역삼"})
        @DisplayName("SESSION 쿠키가 있어도 공개 조회는 200을 반환함")
        void SESSION_쿠키가_있어도_공개_조회는_200을_반환함(String path) throws Exception {
            // given
            willThrow(new RedisConnectionFailureException("세션 저장소 오류"))
                    .given(sessionRepository)
                    .findById(anyString());

            // when & then
            mockMvc.perform(get(path).cookie(sessionCookie)).andExpect(status().isOk());
        }

        @Test
        @DisplayName("SESSION 쿠키가 있는 비공개 경로 요청은 오류가 남")
        void SESSION_쿠키가_있는_비공개_경로_요청은_오류가_남() {
            // given
            willThrow(new RedisConnectionFailureException("세션 저장소 오류"))
                    .given(sessionRepository)
                    .findById(anyString());

            // when
            Throwable thrown =
                    catchThrowable(() -> mockMvc.perform(get("/users/me").cookie(sessionCookie)));

            // then
            assertThat(thrown).isInstanceOf(RedisConnectionFailureException.class);
        }
    }
}
