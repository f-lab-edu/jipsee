package kr.jipsee.chat.repository;

import java.util.List;
import java.util.Optional;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.chat.entity.Chat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    Optional<Chat> findByIdAndUserId(Long id, Long userId);

    @Query("""
            select new kr.jipsee.chat.dto.ChatSummary(c.id, c.title, max(m.createdAt))
            from Chat c join ChatMessage m on m.chatId = c.id
            where c.userId = :userId
            group by c.id, c.title
            order by max(m.id) desc
            """)
    List<ChatSummary> findRecentSummaries(@Param("userId") long userId, Pageable pageable);
}
