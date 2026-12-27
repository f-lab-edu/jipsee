package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;

import kr.jipsee.api.chat.client.TurnstileClient;
import kr.jipsee.api.chat.client.TurnstileResult;
import kr.jipsee.api.chat.config.ChatProperties;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatRequestGuardTest {

    @Mock
    private UserService userService;

    @Mock
    private TurnstileClient turnstileClient;

    @Mock
    private ChatService chatService;

    @Mock
    private BuildingService buildingService;

    private ChatRequestGuard guard;

    @BeforeEach
    void setUp() {
        guard = new ChatRequestGuard(
                userService, turnstileClient, chatService, buildingService, new ChatProperties("model", true));
        given(turnstileClient.verify("token")).willReturn(TurnstileResult.PASSED);
    }

    private static ErrorCode errorCodeOf(Throwable throwable) {
        return ((BusinessException) throwable).getErrorCode();
    }

    @Test
    @DisplayName("공개 설정이 꺼져 있으면 PATH_NOT_FOUND이고 어떤 검사도 호출하지 않음")
    void 공개_설정이_꺼져_있으면_PATH_NOT_FOUND이고_어떤_검사도_호출하지_않음() {
        ChatRequestGuard disabled = new ChatRequestGuard(
                userService, turnstileClient, chatService, buildingService, new ChatProperties("model", false));

        assertThatThrownBy(() -> disabled.check(new ChatMessageRequest(3L, null, "질문", "token"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.PATH_NOT_FOUND));
        then(userService).shouldHaveNoInteractions();
        then(turnstileClient).shouldHaveNoInteractions();
        then(chatService).shouldHaveNoInteractions();
        then(buildingService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("이용 제한 사용자는 ACCOUNT_REJECTED이고 Turnstile을 호출하지 않음")
    void 이용_제한_사용자는_ACCOUNT_REJECTED이고_Turnstile을_호출하지_않음() {
        given(userService.isRestricted(7L)).willReturn(true);

        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(null, null, "질문", "token"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.ACCOUNT_REJECTED));
        then(turnstileClient).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Turnstile 거부는 BOT_SUSPECTED, 사용 불가는 INTERNAL_ERROR이고 대화와 건물을 확인하지 않음")
    void Turnstile_거부는_BOT_SUSPECTED_사용_불가는_INTERNAL_ERROR이고_대화와_건물을_확인하지_않음() {
        given(turnstileClient.verify("rejected")).willReturn(TurnstileResult.REJECTED);
        given(turnstileClient.verify("unavailable")).willReturn(TurnstileResult.UNAVAILABLE);

        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(3L, null, "질문", "rejected"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.BOT_SUSPECTED));
        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(3L, null, "질문", "unavailable"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.INTERNAL_ERROR));
        then(chatService).shouldHaveNoInteractions();
        then(buildingService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("남의 대화는 CHAT_NOT_FOUND이고 건물 확인에 가지 않음")
    void 남의_대화는_CHAT_NOT_FOUND이고_건물_확인에_가지_않음() {
        given(chatService.find(7L, 3L)).willThrow(new BusinessException(ErrorCode.CHAT_NOT_FOUND));

        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(3L, null, "질문", "token"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.CHAT_NOT_FOUND));
        then(buildingService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("형식이 틀렸거나 없는 건물은 BUILDING_NOT_FOUND")
    void 형식이_틀렸거나_없는_건물은_BUILDING_NOT_FOUND() {
        given(buildingService.find(any(BuildingKey.class)))
                .willThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(null, "잘못된-id", "질문", "token"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.BUILDING_NOT_FOUND));
        assertThatThrownBy(() -> guard.check(new ChatMessageRequest(null, "11110-청운동-1-1", "질문", "token"), 7L))
                .satisfies(e -> assertThat(errorCodeOf(e)).isEqualTo(ErrorCode.BUILDING_NOT_FOUND));
    }

    @Test
    @DisplayName("모두 통과하면 이용 제한, Turnstile, 대화 소유, 건물 확인 순서로 검사함")
    void 모두_통과하면_이용_제한_Turnstile_대화_소유_건물_확인_순서로_검사함() {
        assertThatCode(() -> guard.check(new ChatMessageRequest(3L, null, "질문", "token"), 7L))
                .doesNotThrowAnyException();

        InOrder order = inOrder(userService, turnstileClient, chatService);
        then(userService).should(order).isRestricted(7L);
        then(turnstileClient).should(order).verify("token");
        then(chatService).should(order).find(7L, 3L);
    }
}
