package kr.jipsee.user.dto;

import java.io.Serial;
import java.io.Serializable;
import kr.jipsee.user.entity.Provider;

/** 세션에 저장하는 인증 정보. 사용자 id와 로그인 수단만 가짐 */
public record AuthUser(long userId, Provider provider) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}
