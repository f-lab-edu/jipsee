package kr.jipsee.batch.buildingregister;

import kr.jipsee.buildingregister.dto.BuildingRegisterReplaceResult;
import kr.jipsee.buildingregister.service.BuildingRegisterService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

@RequiredArgsConstructor
public class BuildingRegisterWriter implements ItemWriter<BuildingRegisterReplaceItem> {
    private final BuildingRegisterService buildingRegisterService;
    private final BuildingRegisterSummary summary;

    @Override
    public void write(Chunk<? extends BuildingRegisterReplaceItem> chunk) {
        for (BuildingRegisterReplaceItem item : chunk) {
            BuildingRegisterReplaceResult result = buildingRegisterService.replaceByDong(
                    item.target().sigunguCd(), item.target().bjdongCd(), item.rows());
            summary.replaced(item.target(), result.saved(), result.dropped());
        }
    }
}
