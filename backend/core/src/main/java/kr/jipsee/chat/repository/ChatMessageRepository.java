package kr.jipsee.chat.repository;

import java.util.List;
import kr.jipsee.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByChatIdOrderByIdAsc(Long chatId);
}
