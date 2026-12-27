package kr.jipsee.chat.dto;

import java.util.List;

public record ChatSources(List<ChatSource> sources, List<ChatBuildingLink> buildings) {}
