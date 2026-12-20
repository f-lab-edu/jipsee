package kr.jipsee.buildingregister.service;

import static org.assertj.core.api.Assertions.assertThat;

import kr.jipsee.region.LegalDongCsvRepository;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuildingIdConverterTest {

    private final BuildingIdConverter converter =
            new BuildingIdConverter(new RegionService(new LegalDongCsvRepository()));

    @Test
    @DisplayName("대지구분 0은 번과 지의 앞 0을 제거한 N-M 형식으로 변환함")
    void 대지구분_0은_번과_지의_앞_0을_제거한_N_M_형식으로_변환함() {
        assertThat(converter.toBuildingId("11140", "17300", "0", "0012", "0003"))
                .isEqualTo("11140-만리동1가-12-3");
    }

    @Test
    @DisplayName("지가 0이면 -지 없이 N 형식으로 변환함")
    void 지가_0이면_지_없이_N_형식으로_변환함() {
        assertThat(converter.toBuildingId("11140", "17300", "0", "0012", "0000"))
                .isEqualTo("11140-만리동1가-12");
    }

    @Test
    @DisplayName("대지구분 1은 번 앞에 산을 붙임")
    void 대지구분_1은_번_앞에_산을_붙임() {
        assertThat(converter.toBuildingId("11140", "17300", "1", "0087", "0085"))
                .isEqualTo("11140-만리동1가-산87-85");
        assertThat(converter.toBuildingId("11140", "17300", "1", "0087", "0000"))
                .isEqualTo("11140-만리동1가-산87");
    }

    @Test
    @DisplayName("리가 있는 법정동은 읍면동명과 리명을 공백으로 이어 변환함")
    void 리가_있는_법정동은_읍면동명과_리명을_공백으로_이어_변환함() {
        assertThat(converter.toBuildingId("41360", "25622", "0", "0100", "0000"))
                .isEqualTo("41360-화도읍 묵현리-100");
    }

    @Test
    @DisplayName("번이나 지가 숫자가 아니면 변환하지 않음")
    void 번이나_지가_숫자가_아니면_변환하지_않음() {
        assertThat(converter.toBuildingId("11140", "17300", "0", "00A2", "0003"))
                .isNull();
        assertThat(converter.toBuildingId("11140", "17300", "0", "0012", "")).isNull();
    }

    @Test
    @DisplayName("사전에 없는 법정동은 변환하지 않음")
    void 사전에_없는_법정동은_변환하지_않음() {
        assertThat(converter.toBuildingId("11140", "99999", "0", "0012", "0003"))
                .isNull();
    }

    @Test
    @DisplayName("대지구분 2는 변환하지 않음")
    void 대지구분_2는_변환하지_않음() {
        assertThat(converter.toBuildingId("11140", "17300", "2", "0012", "0003"))
                .isNull();
    }
}
