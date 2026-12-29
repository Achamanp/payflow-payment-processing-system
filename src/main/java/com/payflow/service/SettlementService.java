package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettlementService {
  private final DatabaseRepository db;
  private final SettlementRepository settlementStore;
  private final SettlementItemRepository settlementItemStore;
  private final TenantRepository tenantStore;
  private final PaymentTransactionRepository transactionStore;

  @Transactional
  public void run(long tenant, LocalDate day) {
    var b = tenantStore.lockActive(tenant).orElseThrow(() -> error(6));
    ZoneId zone = ZoneId.of("" + b.timeZone);
    check(day.isBefore(LocalDate.now(zone)));
    long end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
    var items = records(transactionStore.unsettled(tenant, end));
    var groups =
        items.stream().collect(java.util.stream.Collectors.groupingBy(r -> n(r, "MERCHANT_ID")));
    groups.forEach(
        (merchant, rows) -> {
          BigDecimal gross = sum(rows, "PAYMENT"),
              refunds = sum(rows, "REFUND"),
              fee = gross.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);
          long id =
              settlementStore.save(
                      Settlement.builder()
                          .tenantId(tenant)
                          .merchantId(merchant)
                          .businessDay(day.toString())
                          .gross(gross)
                          .refunds(refunds)
                          .fee(fee)
                          .net(gross.subtract(fee).subtract(refunds))
                          .build())
                  .id;
          for (var row : rows)
            settlementItemStore.save(
                SettlementItem.builder().tenantId(tenant).batchId(id).txId(n(row, "ID")).build());
          db.event(tenant, "settlement.completed", id);
        });
  }

  private BigDecimal sum(List<Map<String, Object>> rows, String kind) {
    return rows.stream()
        .filter(r -> kind.equals(r.get("KIND")))
        .map(r -> money(r, "AMOUNT"))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
