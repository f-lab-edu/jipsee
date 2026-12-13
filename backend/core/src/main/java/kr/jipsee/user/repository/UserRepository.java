package kr.jipsee.user.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByProviderAndProviderUserId(Provider provider, String providerUserId);

    /** 트랜잭션이 끝날 때까지 쓰기 Lock 유지*/
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findWithLockById(long id);
}
