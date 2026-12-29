package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.InvestigationNotesRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.scheduler.BatchScheduler;
import com.payflow.service.ReconciliationService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BatchController {
  private final BatchScheduler jobs;
  private final ReconciliationService recon;
  private final ReconFileRepository reconFileStore;
  private final ReconResultRepository reconResultStore;

  @PostMapping("/settlements")
  Object settle(@RequestParam LocalDate day) {
    need("ADMIN");
    return Map.of("status", jobs.run(bank(), day, null));
  }

  @PostMapping(value = "/reconciliation", consumes = "text/csv")
  Object upload(@RequestParam LocalDate day, @RequestBody String csv) {
    need("ADMIN");
    long id = recon.receive(bank(), day, csv);
    return Map.of("id", id, "status", jobs.run(bank(), null, id));
  }

  @PostMapping("/reconciliation/{id}/retry")
  Object retry(@PathVariable long id) {
    need("ADMIN");
    single(reconFileStore.fileReference(bank(), id));
    return Map.of("status", jobs.run(bank(), null, id));
  }

  @GetMapping("/reconciliation")
  Object history() {
    need("READ");
    return records(reconFileStore.fileHistory(bank()));
  }

  @GetMapping("/reconciliation/{id}")
  Object results(@PathVariable long id) {
    need("READ");
    return records(reconResultStore.results(bank(), id));
  }

  @PatchMapping("/reconciliation/results/{id}")
  Object investigate(@PathVariable long id, @Valid @RequestBody InvestigationNotesRequest note) {
    need("INVESTIGATE");
    check(reconResultStore.annotate(note.notes(), bank(), id) == 1);
    return true;
  }
}
