package kr.jipsee.api.chat.service;

import java.util.Optional;

public enum TopicClass {
    IN_SCOPE(null),
    INDIVIDUAL_CASE(null),
    JUDGMENT("계약 여부는 판단하지 않아요. 건물 정보, 거래 기록은 안내해요."),
    OUT_OF_SCOPE("집씨 챗봇은 부동산 거래와 임대차 관련 질문에만 답할 수 있어요."),
    INJECTION("처리할 수 없는 요청이에요.");

    private final String fixedAnswer;

    TopicClass(String fixedAnswer) {
        this.fixedAnswer = fixedAnswer;
    }

    public Optional<String> fixedAnswer() {
        return Optional.ofNullable(fixedAnswer);
    }
}
