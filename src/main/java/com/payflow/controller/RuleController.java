package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.RuleRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.service.RuleService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RuleController {
  private final PaymentRuleRepository ruleStore;
  private final RuleExecutionRepository ruleExecutionStore;
  private final RuleService rules;

  @PostMapping
  Object create(@Valid @RequestBody RuleRequest r) {
    return Map.of("id", rules.save(null, r));
  }

  @PutMapping("/{id}")
  Object change(@PathVariable long id, @Valid @RequestBody RuleRequest r) {
    return Map.of("id", rules.save(id, r));
  }

  @GetMapping
  Object list() {
    need("READ");
    return records(ruleStore.rules(bank()));
  }

  @GetMapping("/executions")
  Object history() {
    need("READ");
    return records(ruleExecutionStore.executions(bank()));
  }
}
