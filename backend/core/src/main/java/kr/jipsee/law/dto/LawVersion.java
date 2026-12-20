package kr.jipsee.law.dto;

import java.time.LocalDate;

public record LawVersion(String lawKey, LocalDate effectiveDate) {}
