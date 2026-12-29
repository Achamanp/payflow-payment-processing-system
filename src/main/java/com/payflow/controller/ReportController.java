package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.entity.*;
import com.payflow.entity.TransactionView;
import com.payflow.repository.*;
import com.payflow.repository.TransactionRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReportController {
  private final AccountRepository accountStore;
  private final AuditLogRepository auditLogStore;
  private final JournalEntryRepository journalEntryStore;
  private final BankNotificationRepository notificationStore;
  private final SettlementRepository settlementStore;
  private final SettlementItemRepository settlementItemStore;
  private final PaymentTransactionRepository transactionStore;
  private final TransactionRepository history;

  @GetMapping({"/payments", "/transactions"})
  Object history(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size,
      @RequestParam(required = false) String status) {
    check(page >= 0 && size > 0 && size <= 200);
    org.springframework.data.jpa.domain.Specification<TransactionView> spec =
        (root, query, cb) -> cb.equal(root.get("tenantId"), bank());
    if (actor().merchant() != null) {
      need("OWN");
      var ids = accountStore.merchantAccounts(bank(), actor().merchant());
      spec =
          spec.and(
              (root, q, cb) -> cb.or(root.get("sourceId").in(ids), root.get("destId").in(ids)));
    } else need("READ");
    if (status != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
    var result =
        history.findAll(
            spec,
            org.springframework.data.domain.PageRequest.of(
                page, size, org.springframework.data.domain.Sort.by("id").descending()));
    return Map.of("items", result.getContent(), "total", result.getTotalElements());
  }

  @GetMapping("/dashboard")
  Object dashboard() {
    need("READ");
    return records(transactionStore.dashboard(bank()));
  }

  @GetMapping("/ledger")
  Object ledger() {
    need("READ");
    return records(journalEntryStore.ledger(bank()));
  }

  @GetMapping("/audit")
  Object audit() {
    need("AUDIT");
    return records(auditLogStore.auditTrail(bank()));
  }

  @GetMapping("/notifications")
  Object messages() {
    need("READ");
    return records(notificationStore.inbox(bank()));
  }

  @GetMapping("/settlements")
  Object settlements() {
    need("READ");
    return records(settlementStore.settlements(bank()));
  }

  @GetMapping("/settlements/{id}")
  Object items(@PathVariable long id) {
    need("READ");
    return records(settlementItemStore.items(bank(), id));
  }
}
