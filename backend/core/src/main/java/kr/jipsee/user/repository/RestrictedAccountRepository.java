package kr.jipsee.user.repository;

import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.repository.custom.RestrictedAccountRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RestrictedAccountRepository
        extends JpaRepository<RestrictedAccount, RestrictedAccount.Key>, RestrictedAccountRepositoryCustom {

    boolean existsByProviderAndProviderUserId(Provider provider, String providerUserId);
}
