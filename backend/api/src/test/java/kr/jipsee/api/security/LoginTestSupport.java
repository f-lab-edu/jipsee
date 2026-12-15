package kr.jipsee.api.security;

import kr.jipsee.user.repository.RestrictedAccountRepository;
import kr.jipsee.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;

/** MockMvc와 내장 서버 로그인 통합 테스트가 함께 쓰는 세션 상수와 사용자 데이터 정리 */
abstract class LoginTestSupport {

    static final String SESSION_COOKIE = "SESSION";
    static final String SESSION_KEY_PREFIX = "spring:session:sessions:";

    @Autowired
    UserRepository userRepository;

    @Autowired
    RestrictedAccountRepository restrictedAccounts;

    @AfterEach
    void deleteUsers() {
        restrictedAccounts.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }
}
