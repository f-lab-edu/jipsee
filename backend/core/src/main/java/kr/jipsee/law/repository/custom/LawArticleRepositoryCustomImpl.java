package kr.jipsee.law.repository.custom;

import static kr.jipsee.law.entity.QLaw.law;
import static kr.jipsee.law.entity.QLawArticle.lawArticle;

import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.util.List;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.entity.LawArticle;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class LawArticleRepositoryCustomImpl implements LawArticleRepositoryCustom {
    private final JPAQueryFactory queryFactory;
    private final EntityManager entityManager;

    @Override
    public void replaceByLaw(String lawId, List<LawArticle> articles) {
        queryFactory.delete(lawArticle).where(lawArticle.lawId.eq(lawId)).execute();
        articles.forEach(entityManager::persist);
    }

    @Override
    public List<LawTocEntry> findToc() {
        return queryFactory
                .select(Projections.constructor(
                        LawTocEntry.class,
                        lawArticle.lawId,
                        law.name,
                        lawArticle.articleNumber,
                        lawArticle.branchNumber,
                        lawArticle.title))
                .from(lawArticle)
                .join(law)
                .on(law.id.eq(lawArticle.lawId))
                .where(lawArticle.title.ne(""))
                .orderBy(lawArticle.lawId.asc(), lawArticle.articleNumber.asc(), lawArticle.branchNumber.asc())
                .fetch();
    }
}
