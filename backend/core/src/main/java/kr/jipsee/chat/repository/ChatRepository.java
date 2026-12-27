package kr.jipsee.chat.repository;

import java.util.Optional;
import kr.jipsee.chat.entity.Chat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    Optional<Chat> findByIdAndUserId(Long id, Long userId);
}
