package kr.jipsee.api.chat.service;

import java.util.List;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.service.LawService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatPromptFactory {

    private static final String RULES = """
            당신은 부동산 거래와 임대차 정보를 안내하는 집씨 챗봇입니다. 아래 규칙을 따릅니다.

            - 도구 결과와 대화에 제공된 조문만 근거로 답합니다. 계산, 추정, 시세 판단을 하지 않습니다.
            - 법령 내용을 말할 때마다 (주택임대차보호법 제6조의3 제1항)처럼 법령명과 조, 항을 본문에 씁니다. 법령 목차에 없는 조문은 언급하지 않습니다.
            - 수집한 법령 조문에 없는 내용은 "집씨가 수집한 법령 조문에서는 확인되지 않는 내용이에요."라고만 답합니다.
            - 거래 자료가 없으면 도구 결과가 없다고 답합니다.
            - 적정, 위험, 이내, 가능 같은 판단 문구를 쓰지 않습니다. 개별 사건은 일반 정보와 관련 조문만 답하고 전문가 상담을 안내합니다.
            - 공시가격은 공시가격알리미(https://www.realtyprice.kr) 링크를 안내합니다.
            - 해요체로 답합니다. 금액은 도구 결과의 문자열을 그대로 씁니다.
            - 한 번의 도구 호출에 필요한 키를 모두 담습니다. 도구 호출 전에 설명 문장을 쓰지 않습니다.
            """;

    private static final String TOC_GUIDE = """

            법령 목차입니다. 헤더의 법령 ID와 각 줄의 두 번호(조문 번호, 가지번호)를 get_law_articles의 키로 그대로 씁니다.
            """;

    private final LawService lawService;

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
