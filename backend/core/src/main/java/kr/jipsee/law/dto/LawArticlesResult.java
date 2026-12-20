package kr.jipsee.law.dto;

import java.util.List;

public record LawArticlesResult(
        boolean found,
        List<LawArticleView> articles,
        List<LawArticleKey> missingKeys,
        List<LawArticleKey> rejectedKeys) {}
