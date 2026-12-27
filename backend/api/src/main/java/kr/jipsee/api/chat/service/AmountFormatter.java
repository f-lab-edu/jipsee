package kr.jipsee.api.chat.service;

import java.text.NumberFormat;
import java.util.Locale;

public final class AmountFormatter {

    private static final int MAN_PER_EOK = 10000;

    private AmountFormatter() {}

    public static String format(int amount) {
        int eok = amount / MAN_PER_EOK;
        int man = amount % MAN_PER_EOK;
        String manText = NumberFormat.getIntegerInstance(Locale.US).format(man) + "만원";

        if (eok == 0) {
            return manText;
        }
        if (man == 0) {
            return eok + "억";
        }
        return eok + "억 " + manText;
    }
}
