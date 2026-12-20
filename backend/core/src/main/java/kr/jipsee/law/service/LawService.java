package kr.jipsee.law.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import kr.jipsee.law.dto.LawArticleKey;
import kr.jipsee.law.dto.LawArticleView;
import kr.jipsee.law.dto.LawArticlesResult;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.dto.LawVersion;
import kr.jipsee.law.entity.Law;
import kr.jipsee.law.entity.LawArticle;
import kr.jipsee.law.repository.LawArticleRepository;
import kr.jipsee.law.repository.LawRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LawService {
    private static final int MAX_KEYS = 5;
    private static final DateTimeFormatter EFFECTIVE_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final LawRepository lawRepository;
    private final LawArticleRepository lawArticleRepository;

    public Optional<LawVersion> findStored(String lawId) {
        return lawRepository
                .findById(lawId)
                .map(law -> new LawVersion(law.getLawKey(), LocalDate.parse(law.getEffectiveDate(), EFFECTIVE_DATE)));
    }

    @Transactional
    public void replace(LawDocument document, LocalDateTime loadedAt) {
        String effectiveDate = EFFECTIVE_DATE.format(document.effectiveDate());
        lawRepository
                .findById(document.lawId())
                .ifPresentOrElse(
                        law -> law.update(document.name(), document.lawKey(), effectiveDate, loadedAt),
                        () -> lawRepository.save(Law.create(
                                document.lawId(), document.name(), document.lawKey(), effectiveDate, loadedAt)));
        lawRepository.flush();

        List<LawArticle> articles = document.articles().stream()
                .map(row -> LawArticle.create(
                        document.lawId(), row.articleNumber(), row.branchNumber(), row.title(), row.content()))
                .toList();
        lawArticleRepository.replaceByLaw(document.lawId(), articles);
    }

    public List<LawTocEntry> findToc() {
        return lawArticleRepository.findToc();
    }

    public LawArticlesResult findArticles(List<LawArticleKey> keys) {
        LinkedHashSet<LawArticleKey> distinctKeys = new LinkedHashSet<>(keys);

        if (distinctKeys.size() > MAX_KEYS) {
            return new LawArticlesResult(false, List.of(), List.of(), keys);
        }

        Map<LawArticle.Key, LawArticle> found = lawArticleRepository
                .findAllById(distinctKeys.stream()
                        .map(key -> new LawArticle.Key(key.lawId(), key.articleNumber(), key.branchNumber()))
                        .toList())
                .stream()
                .collect(Collectors.toMap(
                        article -> new LawArticle.Key(
                                article.getLawId(), article.getArticleNumber(), article.getBranchNumber()),
                        Function.identity()));
        Map<String, Law> laws =
                lawRepository
                        .findAllById(found.values().stream()
                                .map(LawArticle::getLawId)
                                .distinct()
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(Law::getId, Function.identity()));

        List<LawArticleView> views = distinctKeys.stream()
                .map(key -> found.get(new LawArticle.Key(key.lawId(), key.articleNumber(), key.branchNumber())))
                .filter(Objects::nonNull)
                .map(article -> toView(article, laws.get(article.getLawId())))
                .toList();
        List<LawArticleKey> missingKeys = distinctKeys.stream()
                .filter(key ->
                        !found.containsKey(new LawArticle.Key(key.lawId(), key.articleNumber(), key.branchNumber())))
                .toList();

        return new LawArticlesResult(true, views, missingKeys, List.of());
    }

    private static LawArticleView toView(LawArticle article, Law law) {
        return new LawArticleView(
                article.getLawId(),
                law.getName(),
                LawArticleLabel.of(article.getArticleNumber(), article.getBranchNumber()),
                article.getTitle(),
                article.getContent(),
                law.getEffectiveDate());
    }
}
