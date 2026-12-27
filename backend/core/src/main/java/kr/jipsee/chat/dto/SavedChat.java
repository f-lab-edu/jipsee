package kr.jipsee.chat.dto;

public record SavedChat(long chatId, String title, boolean created, ChatMessageView message) {}
