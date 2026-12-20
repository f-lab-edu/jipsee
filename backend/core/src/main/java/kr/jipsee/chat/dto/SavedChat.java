package kr.jipsee.chat.dto;

import kr.jipsee.chat.entity.ChatMessage;

public record SavedChat(long chatId, String title, boolean created, ChatMessage message) {}
