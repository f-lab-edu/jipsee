package kr.jipsee.law.dto;

import java.time.LocalDate;

public record LawArticleView(
        String lawId, String lawName, String articleLabel, String title, String content, LocalDate effectiveDate) {}
