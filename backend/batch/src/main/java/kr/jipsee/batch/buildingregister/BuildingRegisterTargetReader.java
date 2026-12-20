package kr.jipsee.batch.buildingregister;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.region.LegalDong;
import kr.jipsee.region.RegionService;
import org.springframework.batch.infrastructure.item.support.AbstractItemCountingItemStreamItemReader;

public class BuildingRegisterTargetReader extends AbstractItemCountingItemStreamItemReader<BuildingRegisterTarget> {
    private final BuildingSearchService buildingSearchService;
    private final RegionService regionService;
    private final BuildingRegisterSummary summary;

    private List<BuildingRegisterTarget> targets = List.of();

    public BuildingRegisterTargetReader(
            BuildingSearchService buildingSearchService, RegionService regionService, BuildingRegisterSummary summary) {
        this.buildingSearchService = buildingSearchService;
        this.regionService = regionService;
        this.summary = summary;
        setName("buildingRegisterTargetReader");
    }

    @Override
    protected BuildingRegisterTarget doRead() {
        int index = getCurrentItemCount() - 1;
        return index < targets.size() ? targets.get(index) : null;
    }

    @Override
    protected void doOpen() {
        List<BuildingRegisterTarget> found = new ArrayList<>();
        int skipped = 0;

        for (LegalDong legalDong : buildingSearchService.findLegalDongs()) {
            Optional<String> bjdongCd = regionService.legalDongCode(legalDong.sigunguCode(), legalDong.name());

            if (bjdongCd.isPresent()) {
                found.add(new BuildingRegisterTarget(legalDong.sigunguCode(), bjdongCd.get()));
            } else {
                skipped++;
            }
        }

        targets = found;
        summary.skippedLegalDongs(skipped);
    }

    @Override
    protected void doClose() {
        targets = List.of();
    }
}
