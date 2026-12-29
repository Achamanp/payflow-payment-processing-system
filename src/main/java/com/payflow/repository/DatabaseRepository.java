package com.payflow.repository;

import static com.payflow.security.TenantContext.*;

import com.payflow.exception.PayflowException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseRepository {

  private final TenantRepository tenants;
  private final OutboxEventRepository events;

  public static PayflowException missing() {
    return new PayflowException(404, "PF1404", "Record missing");
  }

  public static List<Map<String, Object>> records(List<jakarta.persistence.Tuple> results) {
    return results.stream()
        .map(
            tuple -> {
              Map<String, Object> row = new java.util.LinkedHashMap<>();
              for (var item : tuple.getElements())
                row.put(item.getAlias().toUpperCase(java.util.Locale.ROOT), tuple.get(item));
              return row;
            })
        .toList();
  }

  public static Map<String, Object> single(List<jakarta.persistence.Tuple> results) {
    return records(results).stream().findFirst().orElseThrow(DatabaseRepository::missing);
  }

  public static long n(Map<String, Object> row, String col) {
    return ((Number) row.get(col)).longValue();
  }

  public static BigDecimal money(Map<String, Object> row, String col) {
    return new BigDecimal(row.get(col).toString());
  }

  public static String hash(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public static PayflowException error(int i) {
    return new PayflowException(
        new int[] {400, 422, 404, 409, 409, 400, 403, 401, 403, 422, 422}[i],
        "PF" + (1000 + i),
        new String[] {
              "Invalid request",
              "Insufficient balance",
              "Account not found",
              "Account blocked",
              "Idempotency conflict",
              "Invalid amount",
              "Tenant inactive",
              "Unauthorized",
              "Access denied",
              "Refund limit exceeded",
              "Rule rejected payment"
            }
            [i]);
  }

  public static void check(boolean valid) {
    if (!valid) throw error(0);
  }

  public void event(long tenant, String topic, long ref) {
    events.save(
        com.payflow.entity.OutboxEvent.builder()
            .tenantId(tenant)
            .topic(topic)
            .refId(ref)
            .state("NEW")
            .build());
  }

  public void lockBank() {
    tenants.lockActive(bank()).orElseThrow(() -> error(6));
  }
}
