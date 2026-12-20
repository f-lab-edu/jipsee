package kr.jipsee.api.chat.controller;

import java.util.List;
import kr.jipsee.api.chat.dto.ChatLimitResponse;
import kr.jipsee.api.chat.dto.ChatListResponse;
import kr.jipsee.api.chat.dto.ChatResponse;
import kr.jipsee.api.chat.dto.ChatSummaryResponse;
import kr.jipsee.api.chat.service.ChatDailyLimiter;
import kr.jipsee.api.common.ApiResponse;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.user.dto.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final BuildingService buildingService;
    private final ChatDailyLimiter dailyLimiter;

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
        return ApiResponse.of(ChatResponse.from(detail, findBuildingName(detail.buildingId())));
    }

    @DeleteMapping("/chats/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChat(@AuthenticationPrincipal AuthUser authUser, @PathVariable long id) {
        chatService.delete(authUser.userId(), id);
    }

    private String findBuildingName(String buildingId) {
        if (buildingId == null) {
            return null;
        }
        try {
            BuildingInfo info =
                    buildingService.find(BuildingKey.parse(buildingId).orElseThrow(IllegalArgumentException::new));
            return info.name() != null ? info.name() : info.address();
        } catch (BusinessException | IllegalArgumentException exception) {
            return null;
        }
    }
}
