package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.CaseNoteRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CaseController {

  private final AlertRepository alertStore;
  private final InvestigationCaseRepository caseStore;
  private final NoteRepository noteStore;

  @GetMapping("/alerts")
  Object alerts() {
    need("READ");
    return records(alertStore.alerts(bank()));
  }

  @PostMapping("/alerts/{id}/cases")
  Object open(@PathVariable long id) {
    need("INVESTIGATE");

    long key =
        caseStore.save(
                InvestigationCase.builder().tenantId(bank()).alertId(id).status("OPEN").build())
            .id;
    return Map.of("id", key);
  }

  @GetMapping("/cases")
  Object cases() {
    need("READ");
    return records(caseStore.cases(bank()));
  }

  @PostMapping("/cases/{id}/notes")
  @Transactional
  public Object comment(@PathVariable long id, @Valid @RequestBody CaseNoteRequest note) {
    need("INVESTIGATE");
    caseStore.lockOpen(bank(), id).orElseThrow(() -> missing());
    noteStore.save(
        Note.builder()
            .tenantId(bank())
            .caseId(id)
            .author(uid())
            .comments(note.comments())
            .evidence(note.evidence())
            .build());
    return true;
  }

  @GetMapping("/cases/{id}/notes")
  Object comments(@PathVariable long id) {
    need("READ");
    return records(noteStore.notes(bank(), id));
  }

  @PostMapping("/cases/{id}/close")
  Object close(@PathVariable long id) {
    need("INVESTIGATE");
    check(caseStore.closeCase(bank(), id) == 1);
    return true;
  }
}
