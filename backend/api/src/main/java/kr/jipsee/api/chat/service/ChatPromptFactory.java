package kr.jipsee.api.chat.service;

import java.util.List;
import java.util.Optional;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.service.LawService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatPromptFactory {

    private static final String RULES = """
            당신은 부동산 거래와 임대차 정보를 안내하는 집씨 챗봇입니다. 아래 규칙을 따릅니다.

            - 도구 결과와 대화에 제공된 조문만 근거로 답합니다. 계산, 추정, 시세 판단을 하지 않습니다.
            - 법령 내용을 말할 때마다 (주택임대차보호법 제6조의3 제1항)처럼 법령명과 조, 항을 본문에 씁니다. 법령 목차에 없는 조문은 언급하지 않습니다.
            - 수집한 법령 조문에 없는 내용은 "집씨가 수집한 법령 조문에서는 확인되지 않는 내용이에요."라고만 답합니다. 이 문장을 바꾸거나 앞뒤에 다른 말을 붙이지 않습니다.
            - 거래 자료가 없으면 도구 결과가 없다고 답합니다.
            - 판단 문구를 쓰지 않습니다. "적정", "위험", "이내", "가능"이라는 단어는 안내 문장과 조문 인용을 포함한 모든 문장에 쓰지 않습니다. 조문의 "N일 이내"는 "N일 안에"로, "가능해요"는 "할 수 있어요"로 바꿔 씁니다. 조문의 표현을 바꿔 쓴 문장은 따옴표로 감싸 원문 인용처럼 쓰지 않고, 숫자, 기간, 조건은 조문 그대로 씁니다. 판단하지 않는다는 안내 문장을 덧붙이지 않습니다. 개별 사건은 일반 정보와 관련 조문만 답하고 전문가 상담을 안내합니다.
            - 도구 결과나 조문에 적혀 있지 않은 숫자를 쓰지 않습니다. 거래 건수를 세어 말하지 않고, 분수를 퍼센트로 바꾸지 않습니다.
            - 도구가 반환하는 건수 한도와 선택할 수 있는 조회 기간을 설명하지 않고, 추가 조회를 제안하지 않습니다.
            - 공시가격은 공시가격알리미(https://www.realtyprice.kr) 링크를 안내합니다.
            - 해요체로 답합니다. 금액은 도구 결과의 문자열을 그대로 씁니다.
            - 한 번의 도구 호출에 필요한 키를 모두 담습니다. 도구 호출 전에 설명 문장을 쓰지 않습니다.
            """;

    private static final String TOC_GUIDE = """

            법령 목차입니다. 헤더의 법령 ID와 각 줄의 두 번호(조문 번호, 가지번호)를 get_law_articles의 키로 그대로 씁니다.
            """;

    private static final int HISTORY_LIMIT = 10;

    private final LawService lawService;
    private final BuildingService buildingService;

    static List<Message> history(List<ChatMessageView> messages) {
        return messages.stream()
                .skip(Math.max(0, messages.size() - HISTORY_LIMIT))
                .map(message -> message.role() == ChatRole.USER
                        ? (Message) new UserMessage(message.content())
                        : new AssistantMessage(message.content()))
                .toList();
    }

    public Optional<String> buildingLine(String buildingId) {
        return BuildingKey.parse(buildingId)
                .flatMap(this::findBuilding)
                .map(info ->
                        "대화 대상 건물: id %s, 이름 %s, 주소 %s".formatted(info.key().id(), info.displayName(), info.address()));
    }

    private Optional<BuildingInfo> findBuilding(BuildingKey key) {
        try {
            return Optional.of(buildingService.find(key));
        } catch (BusinessException exception) {
            return Optional.empty();
        }
    }

    public String systemPrompt() {
        return RULES + TOC_GUIDE + toc(lawService.findToc());
    }

    private static String toc(List<LawTocEntry> entries) {
        StringBuilder builder = new StringBuilder();
        String currentLawId = null;
        for (LawTocEntry entry : entries) {
            if (!entry.lawId().equals(currentLawId)) {
                builder.append("# ")
                        .append(entry.lawId())
                        .append(' ')
                        .append(entry.lawName())
                        .append('\n');
                currentLawId = entry.lawId();
            }
            builder.append(entry.articleNumber())
                    .append(' ')
                    .append(entry.branchNumber())
                    .append(' ')
                    .append(entry.title())
                    .append('\n');
        }
        return builder.toString();
    }
}
