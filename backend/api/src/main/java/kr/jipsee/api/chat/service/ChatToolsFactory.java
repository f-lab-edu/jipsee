package kr.jipsee.api.chat.service;

import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.law.service.LawService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatToolsFactory {

    private final BuildingSearchService buildingSearchService;
    private final BuildingService buildingService;
    private final LawService lawService;

    public ChatTools create() {
        return new ChatTools(buildingSearchService, buildingService, lawService);
    }
}
