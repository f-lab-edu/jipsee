package kr.jipsee.api.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.jipsee.law.dto.LawArticleKey;

public record LawArticleKeyArgument(
        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"001248", "004950", "014450", "001706"})
        String lawId,

        int articleNumber,
        int branchNumber) {

    public LawArticleKey toKey() {
        return new LawArticleKey(lawId, articleNumber, branchNumber);
    }
}
