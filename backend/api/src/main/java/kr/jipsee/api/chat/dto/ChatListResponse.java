package kr.jipsee.api.chat.dto;

import java.util.List;

public record ChatListResponse(List<ChatSummaryResponse> chats) {}
