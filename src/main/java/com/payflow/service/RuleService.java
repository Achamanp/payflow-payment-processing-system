package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.dto.CachedRule;
import com.payflow.dto.request.RuleRequest;
import com.payflow.entity.*;
import com.payflow.enums.RuleAction;
import com.payflow.enums.RuleField;
import com.payflow.enums.RuleOperator;
import com.payflow.repository.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RuleService {
  private final DatabaseRepository db;
  private final AlertRepository alertStore;
  private final PaymentRuleRepository ruleStore;
  private final RuleExecutionRepository ruleExecutionStore;
  private final TenantRepository tenantStore;
  private final PaymentTransactionRepository transactionStore;
  private final StringRedisTemplate redis;
  private final ObjectMapper json;

  @Value("${pf.integrations}")
  boolean cache;

  @Transactional
  public long save(Long id, RuleRequest r) {
    need("ADMIN");
    db.lockBank();

    PaymentRule rule =
        id == null
            ? PaymentRule.builder().tenantId(bank()).build()
            : ruleStore.findByTenantIdAndId(bank(), id).orElseThrow(() -> missing());
    rule.name = r.ruleName();
    rule.fieldName = r.field().name();
    rule.op = r.operator().name();
    rule.limitValue = r.value();
    rule.decision = r.action().name();
    rule.priorityNo = (long) r.priority();
    rule.active = r.active() ? 1L : 0L;
    ruleStore.save(rule);
    tenantStore.invalidateRules(bank());
    return rule.id;
  }

  private List<CachedRule> load() {
    String key = "rules:" + bank() + ":" + tenantStore.revision(bank());
    if (cache)
      try {
        String hit = redis.opsForValue().get(key);
        if (hit != null) return Arrays.asList(json.readValue(hit, CachedRule[].class));
      } catch (Exception ignored) {
      }
    var items =
        records(ruleStore.enabledRules(bank())).stream()
            .map(
                r ->
                    new CachedRule(
                        n(r, "ID"),
                        RuleField.valueOf("" + r.get("FIELD_NAME")),
                        RuleOperator.valueOf("" + r.get("OP")),
                        money(r, "LIMIT_VALUE"),
                        RuleAction.valueOf("" + r.get("DECISION"))))
            .toList();
    if (cache)
      try {
        redis.opsForValue().set(key, json.writeValueAsString(items), Duration.ofMinutes(10));
      } catch (Exception ignored) {
      }
    return items;
  }

  public RuleAction decide(long tx, long source, BigDecimal amount, boolean blocked) {
    var now =
        ZonedDateTime.now(ZoneId.of((String) single(tenantStore.zone(bank())).get("TIME_ZONE")));
    RuleAction best = blocked ? RuleAction.REJECT : RuleAction.ALLOW;
    for (CachedRule r : load()) {
      BigDecimal actual =
          switch (r.field()) {
            case AMOUNT -> amount;
            case MIDNIGHT_AMOUNT -> now.getHour() == 0 ? amount : BigDecimal.ZERO;
            case BLOCKED_MERCHANT -> blocked ? BigDecimal.ONE : BigDecimal.ZERO;
            case COUNT_1M ->
                BigDecimal.valueOf(
                    transactionStore.recentPayments(
                        bank(), source, System.currentTimeMillis() - 60000));
            case DAILY_TOTAL ->
                amount.add(
                    transactionStore.dailyTotal(
                        bank(),
                        source,
                        now.toLocalDate().atStartOfDay(now.getZone()).toInstant().toEpochMilli()));
          };
      int c = actual.compareTo(r.threshold());
      boolean hit =
          switch (r.op()) {
            case EQUALS -> c == 0;
            case LESS_THAN -> c < 0;
            case GREATER_THAN -> c > 0;
            case GREATER_OR_EQUAL -> c >= 0;
          };
      ruleExecutionStore.save(
          RuleExecution.builder()
              .tenantId(bank())
              .ruleId(r.id())
              .txId(tx)
              .result(hit ? r.action().name() : "NO_MATCH")
              .build());
      if (hit && best.compareTo(r.action()) < 0) best = r.action();
    }
    if (best != RuleAction.ALLOW) {
      alertStore.save(Alert.builder().tenantId(bank()).txId(tx).decision(best.name()).build());
      db.event(bank(), "transaction.alert", tx);
    }
    return best;
  }
}
