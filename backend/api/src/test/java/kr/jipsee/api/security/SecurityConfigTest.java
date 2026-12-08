package kr.jipsee.api.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SecurityConfigTest extends LoginIntegrationTestSupport {

    @Test
    @DisplayName("익명 요청도 데이터 출처 조회는 200을 반환함")
    void 익명_요청도_데이터_출처_조회는_200을_반환함() throws Exception {
        mockMvc.perform(get("/data-sources")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("익명 요청도 2자 이상 키워드의 건물 검색은 200을 반환함")
    void 익명_요청도_2자_이상_키워드의_건물_검색은_200을_반환함() throws Exception {
        mockMvc.perform(get("/buildings").param("keyword", "역삼")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("익명으로 없는 경로를 요청하면 401 UNAUTHENTICATED를 반환함")
    void 익명으로_없는_경로를_요청하면_401_UNAUTHENTICATED를_반환함() throws Exception {
        mockMvc.perform(get("/no-such-path"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.detail").value("로그인이 필요해요."));
    }
}
