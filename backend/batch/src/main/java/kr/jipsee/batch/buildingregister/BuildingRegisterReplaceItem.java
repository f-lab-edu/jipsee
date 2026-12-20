package kr.jipsee.batch.buildingregister;

import java.util.List;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;

public record BuildingRegisterReplaceItem(BuildingRegisterTarget target, List<BuildingRegisterRow> rows) {}
