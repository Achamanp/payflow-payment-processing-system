package com.payflow.scheduler;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.entity.*;
import com.payflow.exception.PayflowException;
import com.payflow.repository.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BatchScheduler {
  private final TenantRepository tenantStore;
  private final Job processing;
  private final JobLauncher launcher;

  @Value("${pf.jobs}")
  boolean enabled;

  public String run(long tenant, LocalDate day, Long file) {
    var p = new JobParametersBuilder().addLong("tenant", tenant);
    if (file != null) p.addLong("file", file);
    else p.addString("day", day.toString());
    try {
      var execution = launcher.run(processing, p.toJobParameters());
      return execution.getStatus().name();
    } catch (JobInstanceAlreadyCompleteException e) {
      return "ALREADY_COMPLETED";
    } catch (Exception e) {
      throw new PayflowException(409, "PF1410", "Job unavailable or already running");
    }
  }

  @Scheduled(cron = "0 * * * * *")
  public void nightly() {
    if (!enabled) return;
    for (var b : records(tenantStore.activeBanks())) {
      var now = ZonedDateTime.now(ZoneId.of("" + b.get("TIME_ZONE")));
      if (now.getMinute() == 0) run(n(b, "ID"), now.toLocalDate().minusDays(1), null);
    }
  }
}
