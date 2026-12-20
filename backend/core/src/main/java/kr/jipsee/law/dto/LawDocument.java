package kr.jipsee.law.dto;

import java.time.LocalDate;
import java.util.List;

public record LawDocument(
        String lawId, String name, String lawKey, LocalDate effectiveDate, List<LawArticleRow> articles) {}
