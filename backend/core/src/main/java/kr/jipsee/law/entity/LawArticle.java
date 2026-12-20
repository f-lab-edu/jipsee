package kr.jipsee.law.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "law_article")
@IdClass(LawArticle.Key.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LawArticle extends BaseEntity {

    @Id
    @Column(columnDefinition = "char(6)")
    private String lawId;

    @Id
    private int articleNumber;

    @Id
    private int branchNumber;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    private LawArticle(String lawId, int articleNumber, int branchNumber, String title, String content) {
        this.lawId = lawId;
        this.articleNumber = articleNumber;
        this.branchNumber = branchNumber;
        this.title = title;
        this.content = content;
    }

    public static LawArticle create(String lawId, int articleNumber, int branchNumber, String title, String content) {
        return new LawArticle(lawId, articleNumber, branchNumber, title, content);
    }

    public record Key(String lawId, int articleNumber, int branchNumber) implements Serializable {}
}
