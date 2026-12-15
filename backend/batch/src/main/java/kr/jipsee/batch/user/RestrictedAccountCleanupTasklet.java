package kr.jipsee.batch.user;

import java.time.LocalDateTime;
import kr.jipsee.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;

/** 보관 기간이 지난 제한 계정 기록 삭제 */
@RequiredArgsConstructor
public class RestrictedAccountCleanupTasklet implements Tasklet {
    private final UserService userService;
    private final LocalDateTime threshold;

    /** 생성 시각이 threshold보다 이전인 제한 계정 기록 삭제 */
    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        userService.deleteRestrictedAccountsCreatedBefore(threshold);

        return RepeatStatus.FINISHED;
    }
}
