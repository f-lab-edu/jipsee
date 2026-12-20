package kr.jipsee.batch.buildingregister;

import java.util.ArrayList;
import java.util.List;
import kr.jipsee.batch.buildingregister.client.BuildingRegisterApiClient;
import kr.jipsee.batch.publicdata.PublicDataApiException;
import kr.jipsee.batch.publicdata.PublicDataPage;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.ItemProcessor;

@RequiredArgsConstructor
public class BuildingRegisterCollectProcessor
        implements ItemProcessor<BuildingRegisterTarget, BuildingRegisterReplaceItem> {
    private final BuildingRegisterApiClient client;

    @Override
    public BuildingRegisterReplaceItem process(BuildingRegisterTarget target) {
        PublicDataPage<BuildingRegisterRow> firstPage = client.fetchPage(target.sigunguCd(), target.bjdongCd(), 1);
        int totalCount = firstPage.totalCount();
        List<BuildingRegisterRow> rows = new ArrayList<>(firstPage.items());
        boolean previousPageHasItems = !firstPage.items().isEmpty();
        int pageNo = 1;

        while (rows.size() < totalCount && previousPageHasItems) {
            PublicDataPage<BuildingRegisterRow> page =
                    client.fetchPage(target.sigunguCd(), target.bjdongCd(), ++pageNo);
            rows.addAll(page.items());
            previousPageHasItems = !page.items().isEmpty();
        }

        if (rows.size() != totalCount) {
            throw new PublicDataApiException("공공데이터 API 응답의 item 개수가 totalCount와 다름: 응답 item 개수 " + rows.size()
                    + ", totalCount " + totalCount + ", 시군구 " + target.sigunguCd() + ", 법정동 " + target.bjdongCd());
        }

        return new BuildingRegisterReplaceItem(target, rows);
    }
}
