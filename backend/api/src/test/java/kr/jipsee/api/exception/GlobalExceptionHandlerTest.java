package kr.jipsee.api.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SecuredWebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @RestController
    static class TestController {

        @GetMapping("/test/param")
        String param(@RequestParam @Positive int value) {
            return "ok";
        }

        @PostMapping(value = "/test/body", consumes = MediaType.APPLICATION_JSON_VALUE)
        String body(@RequestBody String body) {
            return "ok";
        }

        @GetMapping("/test/model")
        String model(@ModelAttribute @Valid ModelRequest request) {
            return "ok";
        }

        @GetMapping("/test/business")
        String business() {
            throw new BusinessException(ErrorCode.BUILDING_NOT_FOUND);
        }

        @GetMapping("/test/rejected")
        String rejected() {
            throw new BusinessException(ErrorCode.ACCOUNT_REJECTED);
        }

        @GetMapping("/test/daily-limit")
        String dailyLimit() {
            throw new BusinessException(ErrorCode.CHAT_DAILY_LIMIT);
        }

        @GetMapping("/test/unhandled")
        String unhandled() {
            throw new IllegalStateException("내부 정보");
        }
    }

    record ModelRequest(
            @Min(value = 1, payload = ValidationPayload.KeywordTooShort.class)
            Integer withPayload,

            @Positive Integer withoutPayload,
            Integer number) {}

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(1L, Provider.GOOGLE), null, List.of()))));
    }

    private static void assertErrorResponse(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.code").value(code));
    }

    @Nested
    @DisplayName("Spring 기본 예외")
    class SpringException {

        @Test
        @DisplayName("검증에 실패하면 VALIDATION_FAILED를 반환함")
        void 검증에_실패하면_VALIDATION_FAILED를_반환함() throws Exception {
            // when
            var result = perform(get("/test/param").param("value", "-1"));

            // then
            assertErrorResponse(result, 400, "VALIDATION_FAILED");
        }

        @Test
        @DisplayName("제약에 payload가 있으면 payload에 매핑된 ErrorCode를 반환함")
        void 제약에_payload가_있으면_payload에_매핑된_ErrorCode를_반환함() throws Exception {
            // when
            var result = perform(get("/test/model").param("withPayload", "0"));

            // then
            assertErrorResponse(result, 400, "KEYWORD_TOO_SHORT");
        }

        @Test
        @DisplayName("제약에 payload가 없으면 VALIDATION_FAILED를 반환함")
        void 제약에_payload가_없으면_VALIDATION_FAILED를_반환함() throws Exception {
            // when
            var result = perform(get("/test/model").param("withoutPayload", "-1"));

            // then
            assertErrorResponse(result, 400, "VALIDATION_FAILED");
        }

        @Test
        @DisplayName("모델 속성의 타입이 맞지 않으면 INVALID_REQUEST를 반환함")
        void 모델_속성의_타입이_맞지_않으면_INVALID_REQUEST를_반환함() throws Exception {
            // when
            var result = perform(get("/test/model").param("number", "a"));

            // then
            assertErrorResponse(result, 400, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("필수 파라미터가 없으면 INVALID_REQUEST를 반환함")
        void 필수_파라미터가_없으면_INVALID_REQUEST를_반환함() throws Exception {
            // when
            var result = perform(get("/test/param"));

            // then
            assertErrorResponse(result, 400, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("없는 경로를 요청하면 PATH_NOT_FOUND를 반환함")
        void 없는_경로를_요청하면_PATH_NOT_FOUND를_반환함() throws Exception {
            // when
            var result = perform(get("/test/missing"));

            // then
            assertErrorResponse(result, 404, "PATH_NOT_FOUND");
        }

        @Test
        @DisplayName("지원하지 않는 요청 방식이면 METHOD_NOT_ALLOWED를 반환함")
        void 지원하지_않는_요청_방식이면_METHOD_NOT_ALLOWED를_반환함() throws Exception {
            // when
            var result = perform(post("/test/param"));

            // then
            assertErrorResponse(result, 405, "METHOD_NOT_ALLOWED");
        }

        @Test
        @DisplayName("지원하지 않는 본문 형식이면 UNSUPPORTED_MEDIA_TYPE을 반환함")
        void 지원하지_않는_본문_형식이면_UNSUPPORTED_MEDIA_TYPE을_반환함() throws Exception {
            // when
            var result =
                    perform(post("/test/body").contentType(MediaType.TEXT_PLAIN).content("body"));

            // then
            assertErrorResponse(result, 415, "UNSUPPORTED_MEDIA_TYPE");
        }
    }

    @Test
    @DisplayName("건물을 찾지 못한 BusinessException이면 404 BUILDING_NOT_FOUND를 반환함")
    void 건물을_찾지_못한_BusinessException이면_404_BUILDING_NOT_FOUND를_반환함() throws Exception {
        // when
        var result = perform(get("/test/business"));

        // then
        assertErrorResponse(result, 404, "BUILDING_NOT_FOUND");
    }

    @Test
    @DisplayName("제한 계정의 BusinessException이면 403 ACCOUNT_REJECTED를 반환함")
    void 제한_계정의_BusinessException이면_403_ACCOUNT_REJECTED를_반환함() throws Exception {
        // when
        var result = perform(get("/test/rejected"));

        // then
        assertErrorResponse(result, 403, "ACCOUNT_REJECTED");
        result.andExpect(jsonPath("$.detail").value("이용이 제한된 계정이에요."));
    }

    @Test
    @DisplayName("일일 한도를 넘긴 BusinessException이면 429 CHAT_DAILY_LIMIT와 고정 문장을 반환함")
    void 일일_한도를_넘긴_BusinessException이면_429_CHAT_DAILY_LIMIT와_고정_문장을_반환함() throws Exception {
        var result = perform(get("/test/daily-limit"));

        assertErrorResponse(result, 429, "CHAT_DAILY_LIMIT");
        result.andExpect(jsonPath("$.detail").value("오늘 질문 20회를 모두 사용했어요. 내일 다시 이용해 주세요."));
    }

    @Test
    @DisplayName("처리하지 못한 예외면 예외 메시지를 노출하지 않고 INTERNAL_ERROR를 반환함")
    void 처리하지_못한_예외면_예외_메시지를_노출하지_않고_INTERNAL_ERROR를_반환함() throws Exception {
        // when
        var result = perform(get("/test/unhandled"));

        // then
        assertErrorResponse(result, 500, "INTERNAL_ERROR");
        result.andExpect(jsonPath("$.detail").value(not(containsString("내부 정보"))));
    }
}
