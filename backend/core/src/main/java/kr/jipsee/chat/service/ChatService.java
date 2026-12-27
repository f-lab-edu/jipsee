package kr.jipsee.chat.service;

import java.util.List;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.Chat;
import kr.jipsee.chat.entity.ChatMessage;
import kr.jipsee.chat.repository.ChatMessageRepository;
import kr.jipsee.chat.repository.ChatRepository;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatService {

    private static final int TITLE_MAX_LENGTH = 40;
    private static final int LIST_SIZE = 50;

    private final ChatRepository chatRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final BuildingService buildingService;

    @Transactional
    public SavedChat save(long userId, Long chatId, String buildingId, String question, ChatAnswer answer) {
        boolean created = chatId == null;
        Chat chat = created
                ? chatRepository.save(Chat.create(userId, buildingId, toTitle(question)))
                : findOwned(userId, chatId);

        chatMessageRepository.save(ChatMessage.question(chat.getId(), question));
        ChatMessage message = chatMessageRepository.save(ChatMessage.answer(chat.getId(), answer));

        return new SavedChat(chat.getId(), chat.getTitle(), created, ChatMessageView.from(message));
    }

    public List<ChatSummary> findRecent(long userId) {
        return chatRepository.findRecentSummaries(userId, PageRequest.of(0, LIST_SIZE));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ChatDetail find(long userId, long chatId) {
        Chat chat = findOwned(userId, chatId);
        List<ChatMessageView> messages = chatMessageRepository.findByChatIdOrderByIdAsc(chatId).stream()
                .map(ChatMessageView::from)
                .toList();
        if (messages.isEmpty()) {
            throw new BusinessException(ErrorCode.CHAT_NOT_FOUND);
        }
        return new ChatDetail(
                chat.getId(),
                chat.getTitle(),
                chat.getBuildingId(),
                findBuildingName(chat.getBuildingId()),
                messages.get(messages.size() - 1).createdAt(),
                messages);
    }

    @Transactional
    public void delete(long userId, long chatId) {
        chatRepository.delete(findOwned(userId, chatId));
    }

    private String findBuildingName(String buildingId) {
        return BuildingKey.parse(buildingId).map(this::findBuildingNameOrNull).orElse(null);
    }

    private String findBuildingNameOrNull(BuildingKey key) {
        try {
            BuildingInfo info = buildingService.find(key);
            return info.name() != null ? info.name() : info.address();
        } catch (BusinessException exception) {
            return null;
        }
    }

    private Chat findOwned(long userId, long chatId) {
        return chatRepository
                .findByIdAndUserId(chatId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CHAT_NOT_FOUND));
    }

    private String toTitle(String question) {
        int end = question.offsetByCodePoints(
                0, Math.min(TITLE_MAX_LENGTH, question.codePointCount(0, question.length())));
        return question.substring(0, end);
    }
}
