package kr.jipsee.law.repository.custom;

import java.util.List;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.entity.LawArticle;

public interface LawArticleRepositoryCustom {

    void replaceByLaw(String lawId, List<LawArticle> articles);

    List<LawTocEntry> findToc();
}
