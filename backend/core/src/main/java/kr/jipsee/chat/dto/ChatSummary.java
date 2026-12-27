package kr.jipsee.chat.dto;

import java.time.LocalDateTime;

public record ChatSummary(long id, String title, LocalDateTime lastMessageAt) {}
