package kr.jipsee.batch.law;

import java.time.Clock;
import kr.jipsee.batch.common.CollectStatusTasklet;
import kr.jipsee.batch.law.LawProperties.LawTarget;
import kr.jipsee.batch.law.client.LawApiClient;
import kr.jipsee.deal.dto.CollectSource;
import kr.jipsee.deal.service.CollectStatusService;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.service.LawService;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class LawJobConfig {
    public static final String DAILY_LAW_JOB = "dailyLawCollectJob";

    @Bean
    Job dailyLawCollectJob(JobRepository jobRepository, Step lawCollectStep, Step lawLoadedAtStep) {
        return new JobBuilder(DAILY_LAW_JOB, jobRepository)
                .start(lawCollectStep)
                .next(lawLoadedAtStep)
                .build();
    }

    @Bean
    Step lawCollectStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            LawProperties properties,
            LawApiClient lawApiClient,
            LawService lawService,
            Clock clock) {
        return new StepBuilder("lawCollectStep", jobRepository)
                .<String, LawDocument>chunk(1)
                .transactionManager(transactionManager)
                .reader(new LawCollectReader(
                        properties.api().oc(),
                        properties.targets().stream().map(LawTarget::id).toList()))
                .processor(new LawCollectProcessor(lawApiClient))
                .writer(new LawCollectWriter(lawService, clock))
                .build();
    }

    @Bean
    Step lawLoadedAtStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            CollectStatusService collectStatusService,
            Clock clock) {
        return new StepBuilder("lawLoadedAtStep", jobRepository)
                .tasklet(new CollectStatusTasklet(collectStatusService, clock, CollectSource.LAW), transactionManager)
                .build();
    }
}
