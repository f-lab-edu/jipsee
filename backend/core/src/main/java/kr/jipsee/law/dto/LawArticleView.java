package kr.jipsee.law.dto;

public record LawArticleView(
        String lawId, String lawName, String articleLabel, String title, String content, String effectiveDate) {}
