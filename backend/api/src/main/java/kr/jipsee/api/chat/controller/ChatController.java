package kr.jipsee.api.chat.controller;

import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatLimitResponse;
import kr.jipsee.api.chat.dto.ChatListResponse;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.api.chat.dto.ChatResponse;
import kr.jipsee.api.chat.dto.ChatSummaryResponse;
import kr.jipsee.api.chat.service.ChatDailyLimiter;
import kr.jipsee.api.chat.service.ChatRequestGuard;
import kr.jipsee.api.chat.service.ChatStreamService;
import kr.jipsee.api.common.ApiResponse;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.user.dto.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ChatDailyLimiter dailyLimiter;
    private final ChatRequestGuard requestGuard;
    private final ChatStreamService streamService;

    @PostMapping("/chats/messages")
    public ResponseEntity<Flux<ServerSentEvent<ChatEvent>>> sendMessage(
            @AuthenticationPrincipal AuthUser authUser, @Valid @RequestBody ChatMessageRequest request) {
        long startedAt = System.nanoTime();
        requestGuard.check(request, authUser.userId());
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        Flux<ServerSentEvent<ChatEvent>> events = streamService.stream(request, authUser.userId(), elapsed)
                .map(event -> event instanceof ChatEvent.Heartbeat
                        ? ServerSentEvent.<ChatEvent>builder().comment("").build()
                        : ServerSentEvent.builder(event).build());
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .cacheControl(CacheControl.noCache().noTransform())
                .header("X-Accel-Buffering", "no")
                .body(events);
    }

    @GetMapping("/chats")
    public ApiResponse<ChatListResponse> getChats(@AuthenticationPrincipal AuthUser authUser) {
        List<ChatSummaryResponse> chats = chatService.findRecent(authUser.userId()).stream()
                .map(ChatSummaryResponse::from)
                .toList();
        return ApiResponse.of(new ChatListResponse(chats));
    }

    @GetMapping("/chats/limit")
    public ApiResponse<ChatLimitResponse> getLimit(@AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.of(new ChatLimitResponse(dailyLimiter.isReached(authUser.userId())));
    }

    @GetMapping("/chats/{id}")
    public ApiResponse<ChatResponse> getChat(@AuthenticationPrincipal AuthUser authUser, @PathVariable long id) {
        ChatDetail detail = chatService.find(authUser.userId(), id);
        return ApiResponse.of(ChatResponse.from(detail));
    }

    @DeleteMapping("/chats/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChat(@AuthenticationPrincipal AuthUser authUser, @PathVariable long id) {
        chatService.delete(authUser.userId(), id);
    }
}
