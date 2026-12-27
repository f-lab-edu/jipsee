package kr.jipsee.user.service;

import java.time.LocalDateTime;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.entity.User;
import kr.jipsee.user.repository.RestrictedAccountRepository;
import kr.jipsee.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 가입과 로그인 판정, 인증 정보 조회, 탈퇴, 제한 계정 정리 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RestrictedAccountRepository restrictedAccountRepository;

    /**
     * 로그인 판정. 제한 계정 기록이 있으면 거부, 사용자 행이 있으면 그 행, 없으면 가입
     * - 최초 로그인이 동시에 발생하는 경우, 호출한 쪽이 새 트랜잭션으로 다시 호출해 처리
     */
    @Transactional
    public AuthUser loginOrSignUp(Provider provider, String providerUserId) {
        if (restrictedAccountRepository.existsByProviderAndProviderUserId(provider, providerUserId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_REJECTED);
        }

        User user = userRepository
                .findByProviderAndProviderUserId(provider, providerUserId)
                .orElseGet(() -> userRepository.save(User.create(provider, providerUserId)));

        return toAuthUser(user);
    }

    /** 사용자 id로 인증 정보 조회. 사용자 행이 없으면 UNAUTHENTICATED */
    public AuthUser findAuthUser(long userId) {
        return userRepository
                .findById(userId)
                .map(this::toAuthUser)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
    }

    public boolean isRestricted(long userId) {
        return userRepository
                        .findById(userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED))
                        .getRestrictedAt()
                != null;
    }

    /** 탈퇴. 이용 제한 시각이 있으면 제한 계정 기록을 남기고 사용자 행 삭제. 사용자 행이 없으면 false */
    @Transactional
    public boolean withdraw(long userId) {
        User user = userRepository.findWithLockById(userId).orElse(null);

        if (user == null) {
            return false;
        }

        if (user.getRestrictedAt() != null) {
            restrictedAccountRepository.save(
                    RestrictedAccount.create(user.getProvider(), user.getProviderUserId(), user.getRestrictedAt()));
        }

        userRepository.delete(user);
        return true;
    }

    /** 생성 시각이 기준 시각보다 이전인 제한 계정 기록(탈퇴 후 보관 기간이 지난 기록) 삭제. 삭제한 행 수 반환 */
    @Transactional
    public long deleteRestrictedAccountsCreatedBefore(LocalDateTime threshold) {
        return restrictedAccountRepository.deleteCreatedBefore(threshold);
    }

    private AuthUser toAuthUser(User user) {
        return new AuthUser(user.getId(), user.getProvider());
    }
}
