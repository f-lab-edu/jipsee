package kr.jipsee.buildingregister.repository;

import kr.jipsee.buildingregister.entity.BuildingRegister;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingRegisterRepository extends JpaRepository<BuildingRegister, String> {}
