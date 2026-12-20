package kr.jipsee.batch.buildingregister;

import java.time.Clock;
import kr.jipsee.batch.buildingregister.client.BuildingRegisterApiClient;
import kr.jipsee.batch.common.CollectStatusTasklet;
import kr.jipsee.buildingregister.service.BuildingRegisterService;
import kr.jipsee.deal.dto.CollectSource;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.deal.service.CollectStatusService;
import kr.jipsee.region.RegionService;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class BuildingRegisterJobConfig {
    public static final String JOB_NAME = "monthlyBuildingRegisterJob";
    public static final String PARAM_TARGET_MONTH = "targetMonth";

    @Bean
    Job monthlyBuildingRegisterJob(
            JobRepository jobRepository, Step buildingRegisterCollectStep, Step buildingRegisterLoadedAtStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(buildingRegisterCollectStep)
                .next(buildingRegisterLoadedAtStep)
                .build();
    }

    @Bean
    Step buildingRegisterCollectStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            BuildingRegisterTargetReader buildingRegisterTargetReader,
            BuildingRegisterApiClient client,
            BuildingRegisterService buildingRegisterService,
            BuildingRegisterSummary summary) {
        return new StepBuilder("buildingRegisterCollectStep", jobRepository)
                .<BuildingRegisterTarget, BuildingRegisterReplaceItem>chunk(1)
                .transactionManager(transactionManager)
                .reader(buildingRegisterTargetReader)
                .processor(new BuildingRegisterCollectProcessor(client))
                .writer(new BuildingRegisterWriter(buildingRegisterService, summary))
                .listener(new BuildingRegisterSummaryListener(summary))
                .build();
    }

    @Bean
    @StepScope
    BuildingRegisterTargetReader buildingRegisterTargetReader(
            BuildingSearchService buildingSearchService, RegionService regionService, BuildingRegisterSummary summary) {
        return new BuildingRegisterTargetReader(buildingSearchService, regionService, summary);
    }

    @Bean
    Step buildingRegisterLoadedAtStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            CollectStatusService collectStatusService,
            Clock clock) {
        return new StepBuilder("buildingRegisterLoadedAtStep", jobRepository)
                .tasklet(
                        new CollectStatusTasklet(collectStatusService, clock, CollectSource.BUILDING_REGISTER),
                        transactionManager)
                .build();
    }
}
