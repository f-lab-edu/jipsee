package kr.jipsee.batch.buildingregister.client;

import java.util.LinkedHashMap;
import java.util.Map;
import kr.jipsee.batch.publicdata.PublicDataApiClient;
import kr.jipsee.batch.publicdata.PublicDataItem;
import kr.jipsee.batch.publicdata.PublicDataPage;
import kr.jipsee.batch.publicdata.PublicDataProperties;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Component
public class BuildingRegisterApiClient extends PublicDataApiClient {
    public static final int PAGE_SIZE = 100;

    static final String PATH = "/BldRgstHubService/getBrTitleInfo";

    public BuildingRegisterApiClient(
            RestClient publicDataRestClient,
            RetryTemplate publicDataRetryTemplate,
            JsonMapper jsonMapper,
            PublicDataProperties properties) {
        super(
                publicDataRestClient,
                publicDataRetryTemplate,
                jsonMapper,
                properties.api().serviceKey());
    }

    public PublicDataPage<BuildingRegisterRow> fetchPage(String sigunguCd, String bjdongCd, int pageNo) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sigunguCd", sigunguCd);
        params.put("bjdongCd", bjdongCd);
        params.put("pageNo", pageNo);
        params.put("numOfRows", PAGE_SIZE);
        String requestInfo = "sigunguCd=" + sigunguCd + ", bjdongCd=" + bjdongCd + ", pageNo=" + pageNo;

        return call(PATH, params, requestInfo).map(BuildingRegisterApiClient::toRow);
    }

    @Override
    protected boolean isSuccess(String resultCode) {
        return "00".equals(resultCode);
    }

    static BuildingRegisterRow toRow(PublicDataItem item) {
        return new BuildingRegisterRow(
                item.requiredText("mgmBldrgstPk"),
                item.requiredText("sigunguCd"),
                item.requiredText("bjdongCd"),
                item.requiredText("platGbCd"),
                item.requiredText("bun"),
                item.requiredText("ji"),
                item.optionalText("bldNm"),
                item.optionalText("dongNm"),
                item.optionalText("etcPurps"),
                item.optionalText("strctCdNm"),
                item.optionalText("useAprDay"),
                item.optionalInt("hhldCnt"),
                item.optionalInt("grndFlrCnt"),
                item.optionalInt("ugrndFlrCnt"),
                item.optionalInt("rideUseElvtCnt"),
                item.optionalInt("indrAutoUtcnt"),
                item.optionalDecimal("totArea"),
                item.optionalText("rserthqkDsgnApplyYn"));
    }
}
