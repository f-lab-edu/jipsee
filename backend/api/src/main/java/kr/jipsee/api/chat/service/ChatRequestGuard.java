package kr.jipsee.api.chat.service;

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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatRequestGuard {

    private final UserService userService;
    private final TurnstileClient turnstileClient;
    private final ChatService chatService;
    private final BuildingService buildingService;
    private final ChatProperties properties;

    public void check(ChatMessageRequest request, long userId) {
        if (!properties.enabled()) {
            throw new BusinessException(ErrorCode.PATH_NOT_FOUND);
        }
        if (userService.isRestricted(userId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_REJECTED);
        }
        TurnstileResult turnstile = turnstileClient.verify(request.turnstileToken());
        if (turnstile == TurnstileResult.REJECTED) {
            throw new BusinessException(ErrorCode.BOT_SUSPECTED);
        }
        if (turnstile == TurnstileResult.UNAVAILABLE) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
        if (request.chatId() != null) {
            chatService.find(userId, request.chatId());
        }
        if (request.buildingId() != null) {
            BuildingKey key = BuildingKey.parse(request.buildingId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.BUILDING_NOT_FOUND));
            buildingService.find(key);
        }
    }
}
