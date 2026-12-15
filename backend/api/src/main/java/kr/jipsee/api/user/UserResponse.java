package kr.jipsee.api.user;

import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;

/** 내 정보 응답 */
public record UserResponse(Provider provider) {

    /** 인증 정보를 응답으로 변환 */
    public static UserResponse from(AuthUser authUser) {
        return new UserResponse(authUser.provider());
    }
}
