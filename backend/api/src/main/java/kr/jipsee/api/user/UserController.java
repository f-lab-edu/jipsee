package kr.jipsee.api.user;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.jipsee.api.common.ApiResponse;
import kr.jipsee.api.security.SessionTerminator;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 내 정보 조회와 탈퇴. 세션의 사용자 행이 없으면 세션을 삭제하고 401 */
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SessionTerminator sessionTerminator;

    /** 내 정보 조회 */
    @GetMapping("/users/me")
    public ApiResponse<UserResponse> getMe(
            @AuthenticationPrincipal AuthUser authUser, HttpServletRequest request, HttpServletResponse response) {
        return ApiResponse.of(UserResponse.from(findUser(authUser, request, response)));
    }

    /** 탈퇴. DB 커밋 뒤 세션 삭제 */
    @DeleteMapping("/users/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(
            @AuthenticationPrincipal AuthUser authUser, HttpServletRequest request, HttpServletResponse response) {
        long userId = findUser(authUser, request, response).userId();
        boolean withdrawn;
        try {
            withdrawn = userService.withdraw(userId);
        } catch (DataAccessException exception) {
            // 같은 사용자의 탈퇴가 먼저 커밋된 경우 401, 사용자 행이 남아 있으면 원래 예외 전달
            findUser(authUser, request, response);
            throw exception;
        }
        sessionTerminator.terminate(request, response);
        // 사용자 확인 뒤 다른 탈퇴가 먼저 커밋된 경우
        if (!withdrawn) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
    }

    private AuthUser findUser(AuthUser authUser, HttpServletRequest request, HttpServletResponse response) {
        try {
            return userService.findAuthUser(authUser.userId());
        } catch (BusinessException exception) {
            sessionTerminator.terminate(request, response);
            throw exception;
        }
    }
}
