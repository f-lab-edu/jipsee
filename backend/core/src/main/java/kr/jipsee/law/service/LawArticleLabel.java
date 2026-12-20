package kr.jipsee.law.service;

public final class LawArticleLabel {

    private LawArticleLabel() {}

    public static String of(int articleNumber, int branchNumber) {
        return branchNumber > 0 ? "제" + articleNumber + "조의" + branchNumber : "제" + articleNumber + "조";
    }
}
