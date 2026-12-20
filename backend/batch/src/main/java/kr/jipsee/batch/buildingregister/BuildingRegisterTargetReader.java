package kr.jipsee.batch.buildingregister;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.region.LegalDong;
import kr.jipsee.region.RegionService;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemStreamReader;

public class BuildingRegisterTargetReader implements ItemStreamReader<BuildingRegisterTarget> {
    static final String LAST_KEY = "buildingRegisterTargetReader.lastKey";

    private final BuildingSearchService buildingSearchService;
    private final RegionService regionService;
    private final BuildingRegisterSummary summary;

    private List<BuildingRegisterTarget> targets = List.of();
    private int position;
    private String lastReadKey = "";

    public BuildingRegisterTargetReader(
            BuildingSearchService buildingSearchService, RegionService regionService, BuildingRegisterSummary summary) {
        this.buildingSearchService = buildingSearchService;
        this.regionService = regionService;
        this.summary = summary;
    }

    @Override
    public void open(ExecutionContext executionContext) {
        String lastCompletedKey = executionContext.getString(LAST_KEY, "");
        int skipped = 0;
        List<BuildingRegisterTarget> found = new ArrayList<>();

        for (LegalDong legalDong : buildingSearchService.findLegalDongs()) {
            Optional<String> bjdongCd = regionService.legalDongCode(legalDong.sigunguCode(), legalDong.name());

            if (bjdongCd.isEmpty()) {
                skipped++;
                continue;
            }

            BuildingRegisterTarget target = new BuildingRegisterTarget(legalDong.sigunguCode(), bjdongCd.get());

            if (key(target).compareTo(lastCompletedKey) > 0) {
                found.add(target);
            }
        }

        found.sort(Comparator.comparing(BuildingRegisterTarget::sigunguCd)
                .thenComparing(BuildingRegisterTarget::bjdongCd));
        targets = found;
        position = 0;
        lastReadKey = lastCompletedKey;
        summary.skippedLegalDongs(skipped);
    }

    @Override
    public BuildingRegisterTarget read() {
        if (position >= targets.size()) {
            return null;
        }

        BuildingRegisterTarget target = targets.get(position++);
        lastReadKey = key(target);

        return target;
    }

    @Override
    public void update(ExecutionContext executionContext) {
        executionContext.putString(LAST_KEY, lastReadKey);
    }

    @Override
    public void close() {
        targets = List.of();
    }

    private static String key(BuildingRegisterTarget target) {
        return target.sigunguCd() + "-" + target.bjdongCd();
    }
}
