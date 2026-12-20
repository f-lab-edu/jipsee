package kr.jipsee.batch.law.client;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import kr.jipsee.batch.law.LawProperties.LawTarget;
import kr.jipsee.law.dto.LawArticleRow;
import kr.jipsee.law.dto.LawDocument;

public final class LawXmlParser {
    private static final String ROOT = "법령";
    private static final String BASIC_INFO = "기본정보";
    private static final String ARTICLE_KIND = "조문";
    private static final String ARTICLE_UNIT = "조문단위";
    private static final Set<String> BASIC_INFO_TAGS = Set.of("법령ID", "법령명_한글", "시행일자");
    private static final Set<String> ARTICLE_FIELD_TAGS = Set.of("조문번호", "조문가지번호", "조문여부", "조문제목");
    private static final Set<String> CONTENT_TAGS = Set.of("조문내용", "항내용", "호내용", "목내용");
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_LAW_KEY_LENGTH = 19;
    private static final int MAX_CONTENT_BYTES = 65535;

    private LawXmlParser() {}

    private record BasicInfo(String lawId, String name, String effectiveDate) {}

    public static LawDocument parse(String xml, LawTarget target) {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

        try {
            XMLStreamReader reader = factory.createXMLStreamReader(new StringReader(xml));
            try {
                return read(reader, target);
            } finally {
                reader.close();
            }
        } catch (XMLStreamException | DateTimeParseException | NumberFormatException e) {
            throw new LawApiException("법령 XML을 해석하지 못함(" + e.getClass().getSimpleName() + "): 법령 ID " + target.id());
        }
    }

    private static LawDocument read(XMLStreamReader reader, LawTarget target) throws XMLStreamException {
        reader.nextTag();

        if (!ROOT.equals(reader.getLocalName())) {
            throw new LawApiException("정상 응답이 아님(루트 " + reader.getLocalName() + "): 법령 ID " + target.id());
        }

        String lawKey = reader.getAttributeValue(null, "법령키");
        BasicInfo info = new BasicInfo(null, null, null);
        List<LawArticleRow> articles = new ArrayList<>();

        while (reader.hasNext()) {
            if (reader.next() != XMLStreamConstants.START_ELEMENT) {
                continue;
            }

            String tag = reader.getLocalName();

            if (BASIC_INFO.equals(tag)) {
                info = readBasicInfo(reader);
            } else if (ARTICLE_UNIT.equals(tag)) {
                readArticle(reader, target).ifPresent(articles::add);
            }
        }

        return toDocument(target, lawKey, info, articles);
    }

    private static BasicInfo readBasicInfo(XMLStreamReader reader) throws XMLStreamException {
        Map<String, String> fields = new HashMap<>();

        while (reader.hasNext()) {
            int event = reader.next();

            if (event == XMLStreamConstants.END_ELEMENT && BASIC_INFO.equals(reader.getLocalName())) {
                break;
            }

            if (event == XMLStreamConstants.START_ELEMENT && BASIC_INFO_TAGS.contains(reader.getLocalName())) {
                fields.put(reader.getLocalName(), text(reader));
            }
        }

        return new BasicInfo(fields.get("법령ID"), fields.get("법령명_한글"), fields.get("시행일자"));
    }

    private static Optional<LawArticleRow> readArticle(XMLStreamReader reader, LawTarget target)
            throws XMLStreamException {
        Map<String, String> fields = new HashMap<>();
        List<String> contents = new ArrayList<>();

        while (reader.hasNext()) {
            int event = reader.next();

            if (event == XMLStreamConstants.END_ELEMENT && ARTICLE_UNIT.equals(reader.getLocalName())) {
                break;
            }

            if (event == XMLStreamConstants.START_ELEMENT) {
                String tag = reader.getLocalName();

                if (CONTENT_TAGS.contains(tag)) {
                    contents.add(text(reader));
                } else if (ARTICLE_FIELD_TAGS.contains(tag)) {
                    fields.put(tag, text(reader));
                }
            }
        }

        int articleNumber = Integer.parseInt(fields.getOrDefault("조문번호", "0"));
        int branchNumber = Integer.parseInt(fields.getOrDefault("조문가지번호", "0"));

        if (!ARTICLE_KIND.equals(fields.get("조문여부")) || !target.includes(articleNumber)) {
            return Optional.empty();
        }

        return Optional.of(new LawArticleRow(
                articleNumber, branchNumber, fields.getOrDefault("조문제목", ""), String.join("\n", contents)));
    }

    private static String text(XMLStreamReader reader) throws XMLStreamException {
        return reader.getElementText().strip();
    }

    private static LawDocument toDocument(
            LawTarget target, String lawKey, BasicInfo info, List<LawArticleRow> articles) {
        String lawId = info.lawId();
        String name = info.name();
        String effectiveDate = info.effectiveDate();

        if (!target.id().equals(lawId)) {
            throw new LawApiException("요청한 법령 ID와 응답의 법령 ID가 다름: 법령 ID " + target.id());
        }

        if (lawKey == null || !lawKey.startsWith(target.id()) || lawKey.length() > MAX_LAW_KEY_LENGTH) {
            throw new LawApiException("법령키가 법령 ID와 맞지 않음: 법령 ID " + target.id());
        }

        if (name == null || name.length() > MAX_NAME_LENGTH || effectiveDate == null) {
            throw new LawApiException("법령명 또는 시행일자가 없거나 법령명이 너무 김: 법령 ID " + target.id());
        }

        validateArticles(target, articles);

        return new LawDocument(
                lawId, name, lawKey, LocalDate.parse(effectiveDate, DateTimeFormatter.BASIC_ISO_DATE), articles);
    }

    private static void validateArticles(LawTarget target, List<LawArticleRow> articles) {
        if (articles.isEmpty()) {
            throw new LawApiException("선택된 조문이 없음: 법령 ID " + target.id());
        }

        if (target.articleFrom() != null
                && articles.stream().noneMatch(article -> article.articleNumber() == target.articleFrom())) {
            throw new LawApiException("설정 범위의 첫 조문이 응답에 없음: 법령 ID " + target.id());
        }

        Set<String> keys = new HashSet<>();

        for (LawArticleRow article : articles) {
            if (!keys.add(article.articleNumber() + "-" + article.branchNumber())) {
                throw new LawApiException("조문 키가 중복됨: 법령 ID " + target.id());
            }

            if (article.title().length() > MAX_TITLE_LENGTH
                    || article.content().getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
                throw new LawApiException("조문 제목 또는 본문이 너무 김: 법령 ID " + target.id());
            }
        }
    }
}
