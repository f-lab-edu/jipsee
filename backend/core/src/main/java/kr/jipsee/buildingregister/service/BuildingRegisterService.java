package kr.jipsee.buildingregister.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;
import kr.jipsee.buildingregister.dto.BuildingRegisterReplaceResult;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import kr.jipsee.buildingregister.entity.BuildingRegister;
import kr.jipsee.buildingregister.repository.BuildingRegisterBulkRepository;
import kr.jipsee.buildingregister.repository.BuildingRegisterRepository;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.region.RegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BuildingRegisterService {
    private final BuildingRegisterRepository registerRepository;
    private final BuildingRegisterBulkRepository bulkRepository;
    private final BuildingIdConverter buildingIdConverter;
    private final BuildingSearchService buildingSearchService;
    private final RegionService regionService;

    public List<BuildingRegisterInfo> findByBuildingId(String buildingId) {
        return registerRepository.findByBuildingIdOrderByDongNameAscManagementRegisterKeyAsc(buildingId).stream()
                .map(register -> new BuildingRegisterInfo(
                        register.getDongName(),
                        register.getUseApprovalDate(),
                        register.getHouseholdCount(),
                        register.getAboveGroundFloorCount(),
                        register.getUndergroundFloorCount(),
                        register.getStructureName(),
                        register.getPassengerElevatorCount(),
                        register.getIndoorSelfPropelledParkingCount(),
                        register.getSeismicDesignApplied()))
                .toList();
    }

    @Transactional
    public BuildingRegisterReplaceResult replaceByDong(
            String sigunguCd, String bjdongCd, List<BuildingRegisterRow> rows) {
        Set<String> dealGroupBuildingIds = regionService
                .legalDongName(sigunguCd, bjdongCd)
                .map(legalDongName -> buildingSearchService.findBuildingIds(sigunguCd, legalDongName))
                .orElse(Set.of());
        List<BuildingRegister> registers = new ArrayList<>();

        for (BuildingRegisterRow row : rows) {
            String buildingId = buildingIdConverter.toBuildingId(
                    row.sigunguCd(), row.bjdongCd(), row.platGbCd(), row.bun(), row.ji());

            if (buildingId != null && dealGroupBuildingIds.contains(buildingId)) {
                registers.add(BuildingRegister.create(row, buildingId));
            }
        }

        bulkRepository.deleteByLegalDong(sigunguCd, bjdongCd);
        bulkRepository.insertAll(registers);

        return new BuildingRegisterReplaceResult(registers.size(), rows.size() - registers.size());
    }
}
