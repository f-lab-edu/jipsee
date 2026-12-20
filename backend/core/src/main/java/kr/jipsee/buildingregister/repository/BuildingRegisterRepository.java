package kr.jipsee.buildingregister.repository;

import java.util.List;
import kr.jipsee.buildingregister.entity.BuildingRegister;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingRegisterRepository extends JpaRepository<BuildingRegister, String> {

    List<BuildingRegister> findByBuildingIdOrderByDongNameAscManagementRegisterKeyAsc(String buildingId);
}
