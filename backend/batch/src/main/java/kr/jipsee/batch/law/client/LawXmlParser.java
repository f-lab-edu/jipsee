package kr.jipsee.batch.law.client;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_LAW_KEY_LENGTH = 19;
    private static final int MAX_CONTENT_BYTES = 65535;

    private LawXmlParser() {}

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
        String lawId = null;
        String name = null;
        String effectiveDate = null;
        List<LawArticleRow> articles = new ArrayList<>();

        boolean inBasicInfo = false;

        while (reader.hasNext()) {
            int event = reader.next();

            if (event == XMLStreamConstants.END_ELEMENT && BASIC_INFO.equals(reader.getLocalName())) {
                inBasicInfo = false;
            }

            if (event != XMLStreamConstants.START_ELEMENT) {
                continue;
            }

            switch (reader.getLocalName()) {
                case BASIC_INFO -> inBasicInfo = true;
                case "법령ID" -> lawId = inBasicInfo ? reader.getElementText().strip() : lawId;
                case "법령명_한글" -> name = inBasicInfo ? reader.getElementText().strip() : name;
                case "시행일자" ->
                    effectiveDate = inBasicInfo ? reader.getElementText().strip() : effectiveDate;
                case "조문단위" -> readArticle(reader, target).ifPresent(articles::add);
                default -> {}
            }
        }

        return toDocument(target, lawKey, lawId, name, effectiveDate, articles);
    }

    private static Optional<LawArticleRow> readArticle(XMLStreamReader reader, LawTarget target)
            throws XMLStreamException {
        int articleNumber = 0;
        int branchNumber = 0;
        String kind = null;
        String title = "";
        List<String> contents = new ArrayList<>();

        while (reader.hasNext()) {
            int event = reader.next();

            if (event == XMLStreamConstants.END_ELEMENT && "조문단위".equals(reader.getLocalName())) {
                break;
            }

            if (event != XMLStreamConstants.START_ELEMENT) {
                continue;
            }

            switch (reader.getLocalName()) {
                case "조문번호" ->
                    articleNumber = Integer.parseInt(reader.getElementText().strip());
                case "조문가지번호" ->
                    branchNumber = Integer.parseInt(reader.getElementText().strip());
                case "조문여부" -> kind = reader.getElementText().strip();
                case "조문제목" -> title = reader.getElementText().strip();
                case "조문내용", "항내용", "호내용", "목내용" ->
                    contents.add(reader.getElementText().strip());
                default -> {}
            }
        }

        if (!ARTICLE_KIND.equals(kind) || !target.includes(articleNumber)) {
            return Optional.empty();
        }

        return Optional.of(new LawArticleRow(articleNumber, branchNumber, title, String.join("\n", contents)));
    }

    private static LawDocument toDocument(
            LawTarget target,
            String lawKey,
            String lawId,
            String name,
            String effectiveDate,
            List<LawArticleRow> articles) {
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
