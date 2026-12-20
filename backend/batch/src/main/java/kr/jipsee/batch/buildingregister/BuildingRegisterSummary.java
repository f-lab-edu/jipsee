package kr.jipsee.batch.buildingregister;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BuildingRegisterSummary {
    private int skippedLegalDongs;
    private int savedRows;
    private final Map<BuildingRegisterTarget, Integer> droppedRows = new LinkedHashMap<>();

    public void reset() {
        skippedLegalDongs = 0;
        savedRows = 0;
        droppedRows.clear();
    }

    public void skippedLegalDongs(int count) {
        skippedLegalDongs = count;
    }

    public void replaced(BuildingRegisterTarget target, int saved, int dropped) {
        savedRows += saved;
        droppedRows.merge(target, dropped, Integer::sum);
    }

    public int skippedLegalDongs() {
        return skippedLegalDongs;
    }

    public int savedRows() {
        return savedRows;
    }

    public Map<BuildingRegisterTarget, Integer> droppedRows() {
        return droppedRows;
    }
}
