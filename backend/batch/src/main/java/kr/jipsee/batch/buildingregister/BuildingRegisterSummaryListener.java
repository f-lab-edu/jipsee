package kr.jipsee.batch.buildingregister;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;

@Slf4j
@RequiredArgsConstructor
public class BuildingRegisterSummaryListener implements StepExecutionListener {
    private final BuildingRegisterSummary summary;

    @Override
    public void beforeStep(StepExecution stepExecution) {
        summary.reset();
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        log.info(
                "건축물대장 수집 요약: 건너뛴 법정동 {}곳, 저장 {}행, 버려진 행이 있는 법정동 {}곳",
                summary.skippedLegalDongs(),
                summary.savedRows(),
                summary.droppedRows().values().stream()
                        .filter(dropped -> dropped > 0)
                        .count());
        summary.droppedRows().forEach((target, dropped) -> {
            if (dropped > 0) {
                log.info("건축물대장 버려진 행: 시군구 {}, 법정동 {}, {}행", target.sigunguCd(), target.bjdongCd(), dropped);
            }
        });

        return null;
    }
}
