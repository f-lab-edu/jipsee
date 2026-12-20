package kr.jipsee.chat.dto;

import java.math.BigDecimal;
import java.util.List;

public record ChatAnswer(
        String content,
        List<ChatSource> sources,
        List<ChatBuildingLink> buildings,
        String model,
        Integer inputTokenCount,
        Integer outputTokenCount,
        Integer cacheReadTokenCount,
        Integer cacheWriteTokenCount,
        BigDecimal cost) {}
