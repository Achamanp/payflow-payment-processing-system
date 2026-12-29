package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.dto.BankEntry;
import com.payflow.entity.*;
import com.payflow.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReconciliationService {

  private final ReconFileRepository reconFileStore;
  private final ReconResultRepository reconResultStore;
  private final TenantRepository tenantStore;
  private final PaymentTransactionRepository transactionStore;

  private Map<String, BankEntry> parse(String csv) {
    check(csv != null && csv.length() <= 1000000);
    var lines = csv.strip().lines().toList();
    check(!lines.isEmpty() && "transaction_id,amount,status".equals(lines.getFirst()));
    Map<String, BankEntry> map = new LinkedHashMap<>();
    for (String line : lines.subList(1, lines.size())) {
      String[] p = line.split(",", -1);
      check(
          p.length == 3
              && p[0].matches("TXN[0-9]{1,19}")
              && p[1].matches("[0-9]{1,17}([.][0-9]{1,2})?")
              && Set.of("SUCCESS", "FAILED", "REJECTED", "REVIEW", "PARTIALLY_REFUNDED", "REFUNDED")
                  .contains(p[2]));
      check(map.put(p[0], new BankEntry(new BigDecimal(p[1]), p[2])) == null);
    }
    return map;
  }

  @Transactional
  public long receive(long tenant, LocalDate day, String csv) {
    parse(csv);

    long id =
        reconFileStore.save(
                ReconFile.builder()
                    .tenantId(tenant)
                    .digest(hash(csv.strip().replace("\r", "")))
                    .businessDay(day.toString())
                    .content(csv)
                    .state("NEW")
                    .build())
            .id;
    return id;
  }

  @Transactional
  public void run(long tenant, long file) {
    var meta = reconFileStore.lockFile(tenant, file).orElseThrow(() -> missing());
    if ("DONE".equals(meta.state)) return;
    var data = parse(meta.content);
    LocalDate day = LocalDate.parse("" + meta.businessDay);
    ZoneId zone = ZoneId.of("" + single(tenantStore.zone(tenant)).get("TIME_ZONE"));
    var rows =
        records(
            transactionStore.dailyPayments(
                tenant,
                day.atStartOfDay(zone).toInstant().toEpochMilli(),
                day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()));
    for (var row : rows) {
      String id = "TXN" + n(row, "ID");
      BankEntry e = data.remove(id);
      save(
          tenant,
          file,
          id,
          e == null
              ? "MISSING_IN_BANK"
              : e.amount().compareTo(money(row, "AMOUNT")) != 0
                  ? "AMOUNT_MISMATCH"
                  : !e.status().equals(row.get("STATUS")) ? "STATUS_MISMATCH" : "MATCHED");
    }
    data.keySet().forEach(id -> save(tenant, file, id, "MISSING_IN_SYSTEM"));
    reconFileStore.complete(tenant, file);
  }

  private void save(long tenant, long file, String id, String result) {
    reconResultStore.save(
        ReconResult.builder().tenantId(tenant).fileId(file).externalId(id).result(result).build());
  }
}
