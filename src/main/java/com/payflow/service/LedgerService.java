package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LedgerService {

  private final AccountRepository accountStore;
  private final JournalEntryRepository journalEntryStore;
  private final JournalLineRepository journalLineStore;

  @org.springframework.transaction.annotation.Transactional(
      propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public void post(long tx, long source, long destination, BigDecimal amount) {
    check(source != destination && amount.signum() > 0);

    long entry =
        journalEntryStore.save(JournalEntry.builder().tenantId(bank()).txId(tx).build()).id;
    line(entry, source, "DEBIT", amount);
    line(entry, destination, "CREDIT", amount);
    if (journalLineStore.balancedLines(bank(), entry) != 2)
      throw new IllegalStateException("Unbalanced journal");
  }

  private void line(long entry, long account, String side, BigDecimal amount) {
    Account row = accountStore.findById(new BankKey(bank(), account)).orElseThrow(() -> error(2));
    row.balance = row.balance.add(side.equals("DEBIT") ? amount.negate() : amount);
    row.updatedAt = java.time.OffsetDateTime.now();
    journalLineStore.save(
        JournalLine.builder()
            .tenantId(bank())
            .entryId(entry)
            .accountId(account)
            .direction(side)
            .amount(amount)
            .build());
  }
}
