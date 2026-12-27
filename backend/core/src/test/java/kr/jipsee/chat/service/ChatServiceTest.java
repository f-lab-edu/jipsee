package kr.jipsee.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.willReturn;

import java.math.BigDecimal;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.Chat;
import kr.jipsee.chat.entity.ChatMessage;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.repository.ChatMessageRepository;
import kr.jipsee.chat.repository.ChatRepository;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.repository.UserRepository;
import kr.jipsee.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ChatServiceTest {

    @Autowired
    ChatService chatService;

    @Autowired
    UserService userService;

    @Autowired
    ChatRepository chatRepository;

    @Autowired
    ChatMessageRepository chatMessageRepository;

    @Autowired
    UserRepository userRepository;

    @MockitoSpyBean
    BuildingService buildingService;

    long userId;

    @BeforeEach
    void setUp() {
        userRepository.deleteAllInBatch();
        userId = userService.loginOrSignUp(Provider.GOOGLE, "chat-service-user").userId();
    }

    @Test
    @DisplayName("새 대화 저장은 대화와 질문, 답변 메시지를 함께 저장하고 답변의 출처, 건물 링크, 모델, 토큰 수, 비용을 기록함")
    void 새_대화_저장은_대화와_질문_답변_메시지를_함께_저장함() {
        SavedChat saved =
                chatService.save(userId, null, "KR-1", "전세 계약 전에 확인할 것", answer("답변 본문", "anthropic/claude-haiku-5.5"));

        assertThat(saved.created()).isTrue();
        assertThat(saved.message().role()).isEqualTo(ChatRole.ASSISTANT);
        assertThat(saved.message().content()).isEqualTo("답변 본문");
        assertThat(saved.message().sources()).containsExactly(new ChatSource("출처: 국토교통부 실거래가", "2026년 11월 기준", null));
        assertThat(saved.title()).isEqualTo("전세 계약 전에 확인할 것");
        assertThat(chatRepository.findAll())
                .extracting(Chat::getUserId, Chat::getBuildingId, Chat::getTitle)
                .containsExactly(tuple(userId, "KR-1", "전세 계약 전에 확인할 것"));
        List<ChatMessage> messages = chatMessageRepository.findAll();
        assertThat(messages)
                .extracting(ChatMessage::getRole, ChatMessage::getContent)
                .containsExactly(tuple(ChatRole.USER, "전세 계약 전에 확인할 것"), tuple(ChatRole.ASSISTANT, "답변 본문"));
        ChatMessage assistant = messages.get(1);
        assertThat(assistant.getSources()).containsExactly(new ChatSource("출처: 국토교통부 실거래가", "2026년 11월 기준", null));
        assertThat(assistant.getBuildings()).containsExactly(new ChatBuildingLink("KR-1", "집씨빌"));
        assertThat(assistant.getModel()).isEqualTo("anthropic/claude-haiku-5.5");
        assertThat(assistant.getInputTokenCount()).isEqualTo(100);
        assertThat(assistant.getOutputTokenCount()).isEqualTo(20);
        assertThat(assistant.getCacheReadTokenCount()).isEqualTo(10);
        assertThat(assistant.getCacheWriteTokenCount()).isEqualTo(5);
        assertThat(assistant.getCost()).isEqualByComparingTo("0.00123456");
        assertThat(messages.get(0).getSources()).isNull();
    }

    @Test
    @DisplayName("제목은 첫 질문의 앞 40자")
    void 제목은_첫_질문의_앞_40자() {
        String question = "가".repeat(41);

        SavedChat saved = chatService.save(userId, null, null, question, answer("답", "m"));

        assertThat(saved.title()).isEqualTo("가".repeat(40));
    }

    @Test
    @DisplayName("기존 대화에 저장하면 대화를 새로 만들지 않고 메시지 2개만 추가함")
    void 기존_대화에_저장하면_대화를_새로_만들지_않고_메시지_2개만_추가함() {
        SavedChat first = chatService.save(userId, null, null, "첫 질문", answer("첫 답", "m"));

        SavedChat second = chatService.save(userId, first.chatId(), null, "둘째 질문", answer("둘째 답", "m"));

        assertThat(second.created()).isFalse();
        assertThat(second.chatId()).isEqualTo(first.chatId());
        assertThat(chatRepository.count()).isEqualTo(1);
        assertThat(chatMessageRepository.count()).isEqualTo(4);
    }

    @Test
    @DisplayName("메시지가 없는 대화의 조회는 CHAT_NOT_FOUND")
    void 메시지가_없는_대화의_조회는_CHAT_NOT_FOUND() {
        Chat chat = chatRepository.save(Chat.create(userId, null, "제목"));

        Throwable thrown = catchThrowable(() -> chatService.find(userId, chat.getId()));

        assertThat(thrown)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.CHAT_NOT_FOUND));
    }

    @Test
    @DisplayName("남의 대화와 없는 대화에는 저장하지 않고 CHAT_NOT_FOUND")
    void 남의_대화와_없는_대화에는_저장하지_않고_CHAT_NOT_FOUND() {
        long otherUserId = userService.loginOrSignUp(Provider.GOOGLE, "g-2").userId();
        SavedChat others = chatService.save(otherUserId, null, null, "남의 질문", answer("답", "m"));

        Throwable foreign =
                catchThrowable(() -> chatService.save(userId, others.chatId(), null, "질문", answer("답", "m")));
        Throwable missing =
                catchThrowable(() -> chatService.save(userId, Long.MAX_VALUE, null, "질문", answer("답", "m")));

        assertThat(foreign)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CHAT_NOT_FOUND));
        assertThat(missing)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CHAT_NOT_FOUND));
        assertThat(chatMessageRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("저장 도중 실패하면 대화와 메시지 모두 저장되지 않음")
    void 저장_도중_실패하면_대화와_메시지_모두_저장되지_않음() {
        Throwable thrown = catchThrowable(() -> chatService.save(userId, null, null, "질문", answer(null, "m")));

        assertThat(thrown).isInstanceOf(DataAccessException.class);
        assertThat(chatRepository.count()).isZero();
        assertThat(chatMessageRepository.count()).isZero();
    }

    @Test
    @DisplayName("대화 목록은 마지막 메시지 최근 순 50개이고 대화 51개이면 가장 오래된 1개를 제외하며 남의 대화는 포함하지 않음")
    void 대화_목록은_마지막_메시지_최근_순_50개() {
        long otherUserId = userService.loginOrSignUp(Provider.GOOGLE, "g-2").userId();
        chatService.save(otherUserId, null, null, "남의 질문", answer("답", "m"));
        for (int i = 1; i <= 51; i++) {
            chatService.save(userId, null, null, "질문 " + i, answer("답", "m"));
        }

        List<ChatSummary> chats = chatService.findRecent(userId);

        assertThat(chats).hasSize(50);
        assertThat(chats.get(0).title()).isEqualTo("질문 51");
        assertThat(chats.get(49).title()).isEqualTo("질문 2");
    }

    @Test
    @DisplayName("이어서 질문한 대화는 마지막 메시지가 최근인 순서로 앞에 오고 조회는 메시지 전체를 id 순으로 반환함")
    void 이어서_질문한_대화는_앞에_오고_조회는_메시지_전체를_id_순으로_반환함() {
        SavedChat first = chatService.save(userId, null, "KR-1", "첫 질문", answer("첫 답", "m"));
        chatService.save(userId, null, null, "다른 질문", answer("다른 답", "m"));
        chatService.save(userId, first.chatId(), null, "둘째 질문", answer("둘째 답", "m"));

        List<ChatSummary> chats = chatService.findRecent(userId);
        ChatDetail detail = chatService.find(userId, first.chatId());

        assertThat(chats).extracting(ChatSummary::title).containsExactly("첫 질문", "다른 질문");
        assertThat(detail.buildingId()).isEqualTo("KR-1");
        assertThat(detail.messages())
                .extracting(ChatMessageView::content)
                .containsExactly("첫 질문", "첫 답", "둘째 질문", "둘째 답");
    }

    @Test
    @DisplayName("삭제는 대화와 메시지를 지우고 남의 대화와 없는 대화의 조회와 삭제는 CHAT_NOT_FOUND")
    void 삭제는_대화와_메시지를_지우고_남의_대화와_없는_대화의_조회와_삭제는_CHAT_NOT_FOUND() {
        long otherUserId = userService.loginOrSignUp(Provider.GOOGLE, "g-2").userId();
        SavedChat others = chatService.save(otherUserId, null, null, "남의 질문", answer("답", "m"));
        SavedChat mine = chatService.save(userId, null, null, "내 질문", answer("답", "m"));

        Throwable foreignFind = catchThrowable(() -> chatService.find(userId, others.chatId()));
        Throwable foreignDelete = catchThrowable(() -> chatService.delete(userId, others.chatId()));
        Throwable missing = catchThrowable(() -> chatService.delete(userId, Long.MAX_VALUE));
        chatService.delete(userId, mine.chatId());

        for (Throwable thrown : List.of(foreignFind, foreignDelete, missing)) {
            assertThat(thrown)
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CHAT_NOT_FOUND));
        }
        assertThat(chatRepository.findAll()).extracting(Chat::getUserId).containsExactly(otherUserId);
        assertThat(chatMessageRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("대화 조회의 건물 이름은 건물의 이름, 이름이 없으면 주소이고 건물이 사라졌거나 건물 id가 없으면 null이고 건물 조회 예외가 대화 조회를 실패시키지 않음")
    void 대화_조회의_건물_이름은_이름_없으면_주소_건물이_없으면_null() {
        SavedChat named = chatService.save(userId, null, "11110-청운동-1-1", "질문", answer("답", "m"));
        SavedChat unnamed = chatService.save(userId, null, "11110-청운동-2-2", "질문", answer("답", "m"));
        SavedChat gone = chatService.save(userId, null, "11110-청운동-3-3", "질문", answer("답", "m"));
        SavedChat none = chatService.save(userId, null, null, "질문", answer("답", "m"));
        willReturn(new BuildingInfo(null, "집씨빌", "서울 종로구 청운동 1-1", List.of(), List.of()))
                .given(buildingService)
                .find(new BuildingKey("11110", "청운동", "1-1"));
        willReturn(new BuildingInfo(null, null, "서울 종로구 청운동 2-2", List.of(), List.of()))
                .given(buildingService)
                .find(new BuildingKey("11110", "청운동", "2-2"));

        assertThat(chatService.find(userId, named.chatId()).buildingName()).isEqualTo("집씨빌");
        assertThat(chatService.find(userId, unnamed.chatId()).buildingName()).isEqualTo("서울 종로구 청운동 2-2");
        assertThat(chatService.find(userId, gone.chatId()).buildingName()).isNull();
        assertThat(chatService.find(userId, none.chatId()).buildingName()).isNull();
    }

    private ChatAnswer answer(String content, String model) {
        return new ChatAnswer(
                content,
                List.of(new ChatSource("출처: 국토교통부 실거래가", "2026년 11월 기준", null)),
                List.of(new ChatBuildingLink("KR-1", "집씨빌")),
                model,
                100,
                20,
                10,
                5,
                new BigDecimal("0.00123456"));
    }
}
