package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AmountFormatterTest {

    @Test
    @DisplayName("1억 미만은 쉼표를 붙인 만원 단위 문자열로 만듦")
    void 일억_미만은_쉼표를_붙인_만원_단위_문자열로_만듦() {
        assertThat(AmountFormatter.format(9500)).isEqualTo("9,500만원");
    }

    @Test
    @DisplayName("1억 이상이고 나머지가 있으면 억과 만원을 함께 만듦")
    void 일억_이상이고_나머지가_있으면_억과_만원을_함께_만듦() {
        assertThat(AmountFormatter.format(24000)).isEqualTo("2억 4,000만원");
    }

    @Test
    @DisplayName("1억 단위로 나누어떨어지면 억만 만듦")
    void 일억_단위로_나누어떨어지면_억만_만듦() {
        assertThat(AmountFormatter.format(30000)).isEqualTo("3억");
    }
}
