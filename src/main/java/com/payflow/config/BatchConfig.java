package com.payflow.config;

import com.payflow.service.ReconciliationService;
import com.payflow.service.SettlementService;
import java.time.LocalDate;
import org.springframework.batch.core.*;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@org.springframework.scheduling.annotation.EnableScheduling
public class BatchConfig {
  @Bean
  Job processing(
      JobRepository repository,
      PlatformTransactionManager manager,
      SettlementService settlement,
      ReconciliationService reconciliation) {
    var step =
        new StepBuilder("processBank", repository)
            .tasklet(
                (contribution, context) -> {
                  var params = contribution.getStepExecution().getJobParameters();
                  long tenant = params.getLong("tenant");
                  if (params.getLong("file") != null)
                    reconciliation.run(tenant, params.getLong("file"));
                  else settlement.run(tenant, LocalDate.parse(params.getString("day")));
                  return RepeatStatus.FINISHED;
                },
                manager)
            .build();
    return new JobBuilder("payflow", repository).start(step).build();
  }
}
