package kr.jipsee.api.chat.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

class ChatPropertiesTest {

    private static boolean enabledOf(Map<String, String> source) {
        return new Binder(new MapConfigurationPropertySource(source))
                .bindOrCreate("jipsee.chat", ChatProperties.class)
                .enabled();
    }

    @Test
    @DisplayName("공개 설정 값이 없거나 빈 값이거나 false면 꺼짐이고 true면 켜짐")
    void 공개_설정_값이_없거나_빈_값이거나_false면_꺼짐이고_true면_켜짐() {
        assertThat(enabledOf(Map.of())).isFalse();
        assertThat(enabledOf(Map.of("jipsee.chat.enabled", ""))).isFalse();
        assertThat(enabledOf(Map.of("jipsee.chat.enabled", "false"))).isFalse();
        assertThat(enabledOf(Map.of("jipsee.chat.enabled", "true"))).isTrue();
    }
}
