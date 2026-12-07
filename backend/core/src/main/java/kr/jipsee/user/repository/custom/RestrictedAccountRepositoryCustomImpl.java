package kr.jipsee.user.repository.custom;

import static kr.jipsee.user.entity.QRestrictedAccount.restrictedAccount;

import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RestrictedAccountRepositoryCustomImpl implements RestrictedAccountRepositoryCustom {
    private final JPAQueryFactory queryFactory;

    @Override
    public long deleteCreatedBefore(LocalDateTime threshold) {
        return queryFactory
                .delete(restrictedAccount)
                .where(restrictedAccount.createdAt.lt(threshold))
                .execute();
    }
}
