package kr.jipsee.user.repository;

import java.util.Optional;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByProviderAndProviderUserId(Provider provider, String providerUserId);
}
