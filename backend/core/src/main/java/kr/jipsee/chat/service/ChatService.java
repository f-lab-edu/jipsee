package kr.jipsee.chat.service;

import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.Chat;
import kr.jipsee.chat.entity.ChatMessage;
import kr.jipsee.chat.repository.ChatMessageRepository;
import kr.jipsee.chat.repository.ChatRepository;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatService {

    private static final int TITLE_MAX_LENGTH = 40;

    private final ChatRepository chatRepository;
    private final ChatMessageRepository chatMessageRepository;

    @Transactional
    public SavedChat save(long userId, Long chatId, String buildingId, String question, ChatAnswer answer) {
        boolean created = chatId == null;
        Chat chat = created
                ? chatRepository.save(Chat.create(userId, buildingId, toTitle(question)))
                : chatRepository
                        .findByIdAndUserId(chatId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.CHAT_NOT_FOUND));

        chatMessageRepository.save(ChatMessage.question(chat.getId(), question));
        ChatMessage message = chatMessageRepository.save(ChatMessage.answer(chat.getId(), answer));

        return new SavedChat(chat.getId(), chat.getTitle(), created, ChatMessageView.from(message));
    }

    private String toTitle(String question) {
        int end = question.offsetByCodePoints(
                0, Math.min(TITLE_MAX_LENGTH, question.codePointCount(0, question.length())));
        return question.substring(0, end);
    }
}
