package kr.jipsee.law.repository;

import kr.jipsee.law.entity.LawArticle;
import kr.jipsee.law.repository.custom.LawArticleRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LawArticleRepository extends JpaRepository<LawArticle, LawArticle.Key>, LawArticleRepositoryCustom {}
