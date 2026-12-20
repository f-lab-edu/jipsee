package kr.jipsee.batch.buildingregister;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import kr.jipsee.global.TimeZones;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuildingRegisterJobParametersProviderTest {

    @Test
    @DisplayName("targetMonth는 시계 기준 한국 시간의 yyyy-MM임")
    void targetMonth는_시계_기준_한국_시간의_yyyy_MM임() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T16:00:00Z"), TimeZones.SEOUL);

        BuildingRegisterJobParametersProvider provider = new BuildingRegisterJobParametersProvider(clock);

        assertThat(provider.jobName()).isEqualTo("monthlyBuildingRegisterJob");
        assertThat(provider.create().getString("targetMonth")).isEqualTo("2027-01");
    }
}
