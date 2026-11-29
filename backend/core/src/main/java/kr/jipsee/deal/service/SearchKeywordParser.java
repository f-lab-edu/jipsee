package kr.jipsee.deal.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import kr.jipsee.deal.dto.RegionFilter;
import kr.jipsee.deal.dto.SearchCondition;
import kr.jipsee.region.LegalDong;
import kr.jipsee.region.RegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 검색어를 단어로 나누고 종류별로 분류해 SearchCondition 생성
 * - 지번, 정확 일치 시군구, 법정동 정확 일치이면서 시군구 접두 일치(두 조건의 합집합), 정확 일치 법정동, 접두 일치 시군구, 접두 일치 법정동, 이름 순서로 처음 맞는 종류로 분류
 */
@Component
@RequiredArgsConstructor
public class SearchKeywordParser {

    private static final Pattern LOT_WORD = Pattern.compile("^산?\\d+(-\\d+)?$");
    private static final Pattern NUMERIC_LOT_WORD = Pattern.compile("^\\d+(-\\d+)?$");
    private static final Pattern LETTER_OR_DIGIT = Pattern.compile("[\\p{L}\\p{N}]");
    private static final String MOUNTAIN = "산";
    private static final int FULLTEXT_MIN_LENGTH = 2;

    private final RegionService regionService;

    /** 검색어를 검색 조건으로 변환 */
    public SearchCondition parse(String keyword) {
        List<String> lotWords = new ArrayList<>();
        List<String> fulltextWords = new ArrayList<>();
        List<String> nameWords = new ArrayList<>();
        List<RegionFilter> regionWords = new ArrayList<>();

        for (String word : splitWords(keyword)) {
            if (LOT_WORD.matcher(word).matches()) {
                lotWords.add(word);
            } else if (!addRegionWord(word, regionWords)) {
                nameWords.add(word);

                if (word.length() >= FULLTEXT_MIN_LENGTH) {
                    fulltextWords.add(word);
                }
            }
        }

        return new SearchCondition(lotWords, toRegionFilter(regionWords), fulltextWords, nameWords);
    }

    /** 지역 단어이면 조건을 추가하고 true 반환. 시군구 정확, 합집합, 법정동 정확, 시군구 접두, 법정동 접두 순으로 처음 맞는 조건 사용 */
    private boolean addRegionWord(String word, List<RegionFilter> regionWords) {
        RegionFilter filter = regionFilterOf(word);

        if (filter == null) {
            return false;
        }

        regionWords.add(filter);

        return true;
    }

    /** 단어의 지역 조건. 지역 단어가 아니면 null */
    private RegionFilter regionFilterOf(String word) {
        List<String> exactSigungu = regionService.sigunguCodesByName(word);

        if (!exactSigungu.isEmpty()) {
            return RegionFilter.sigungu(Set.copyOf(exactSigungu));
        }

        List<LegalDong> exactLegalDongs = regionService.legalDongsByName(word);
        List<String> prefixSigungu = regionService.sigunguCodesByPrefix(word);

        if (!exactLegalDongs.isEmpty()) {
            return prefixSigungu.isEmpty()
                    ? RegionFilter.legalDong(exactLegalDongs)
                    : RegionFilter.union(Set.copyOf(prefixSigungu), exactLegalDongs);
        }

        if (!prefixSigungu.isEmpty()) {
            return RegionFilter.sigungu(Set.copyOf(prefixSigungu));
        }

        List<LegalDong> prefixLegalDongs = regionService.legalDongsByPrefix(word);

        return prefixLegalDongs.isEmpty() ? null : RegionFilter.legalDong(prefixLegalDongs);
    }

    /** 공백으로 나누고 큰따옴표와 문자나 숫자가 없는 단어를 제거한 뒤 산과 지번을 합치고 중복을 제거 */
    private List<String> splitWords(String keyword) {
        List<String> cleaned = new ArrayList<>();

        for (String word : keyword.strip().split("\\s+")) {
            String unquoted = word.replace("\"", "");

            if (LETTER_OR_DIGIT.matcher(unquoted).find()) {
                cleaned.add(unquoted);
            }
        }

        List<String> merged = new ArrayList<>();

        for (String word : cleaned) {
            int last = merged.size() - 1;
            boolean lotAfterMountain = last >= 0
                    && MOUNTAIN.equals(merged.get(last))
                    && NUMERIC_LOT_WORD.matcher(word).matches();

            if (lotAfterMountain) {
                merged.set(last, MOUNTAIN + word);
            } else {
                merged.add(word);
            }
        }

        return merged.stream().distinct().toList();
    }

    /**
     * 지역 단어의 AND 조건 계산
     * - 시군구 단어가 여러 개이면 코드의 교집합
     * - 법정동 단어가 여러 개이면 한 행이 두 법정동 이름을 가질 수 없으므로 NONE
     * - 시군구와 법정동이 함께 있으면 법정동을 그 시군구 코드로 제한
     * - 합집합 단어는 (코드 또는 법정동 쌍) 조건이므로 다른 단어와 코드끼리, 법정동 쌍끼리, 코드와 법정동 쌍 교차로 AND
     */
    private RegionFilter toRegionFilter(List<RegionFilter> regionWords) {
        if (regionWords.isEmpty()) {
            return RegionFilter.absent();
        }

        long legalDongWordCount = regionWords.stream()
                .filter(word -> word.status() == RegionFilter.Status.LEGAL_DONG)
                .count();

        if (legalDongWordCount > 1) {
            return RegionFilter.none();
        }

        RegionFilter merged = regionWords.get(0);

        for (RegionFilter word : regionWords.subList(1, regionWords.size())) {
            merged = and(merged, word);
        }

        return merged;
    }

    /** (코드1 또는 쌍1) 그리고 (코드2 또는 쌍2)를 (코드 또는 쌍) 형태로 계산 */
    private RegionFilter and(RegionFilter left, RegionFilter right) {
        Set<String> codes = new HashSet<>(left.sigunguCodes());
        codes.retainAll(right.sigunguCodes());

        Set<LegalDong> pairs = new LinkedHashSet<>();
        right.legalDongs().stream()
                .filter(legalDong -> left.sigunguCodes().contains(legalDong.sigunguCode()))
                .forEach(pairs::add);
        left.legalDongs().stream()
                .filter(legalDong -> right.sigunguCodes().contains(legalDong.sigunguCode()))
                .forEach(pairs::add);
        left.legalDongs().stream().filter(right.legalDongs()::contains).forEach(pairs::add);

        return RegionFilter.of(codes, List.copyOf(pairs));
    }
}
