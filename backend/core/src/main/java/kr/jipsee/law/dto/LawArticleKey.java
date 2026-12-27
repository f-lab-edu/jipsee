package kr.jipsee.law.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LawArticleKey(
        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"001248", "004950", "014450", "001706"})
        String lawId,

        int articleNumber,
        int branchNumber) {}
