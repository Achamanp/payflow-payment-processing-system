package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.PaymentRequest;
import com.payflow.dto.response.PaymentResponse;
import com.payflow.entity.*;
import com.payflow.enums.RuleAction;
import com.payflow.repository.*;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {
  private final DatabaseRepository db;
  private final AccountRepository accountStore;
  private final IdempotencyRepository idempotencyStore;
  private final MerchantRepository merchantStore;
  private final RefundRepository refundStore;
  private final PaymentTransactionRepository transactionStore;
  private final LedgerService ledger;
  private final RuleService rules;

  private PaymentResponse result(long id, String status, BigDecimal amount) {
    return new PaymentResponse(
        "TXN" + id,
        status,
        amount,
        "INR",
        "SUCCESS".equals(status) ? "Payment processed successfully" : status);
  }

  private BigDecimal valid(BigDecimal a) {
    if (a == null
        || a.signum() <= 0
        || a.stripTrailingZeros().scale() > 2
        || a.compareTo(BigDecimal.TEN.pow(17)) >= 0) throw error(5);
    return a.setScale(2);
  }

  private PaymentResponse prior(String key, String digest, BigDecimal amount) {
    check(key != null && !key.isBlank() && key.length() <= 128);
    var found = idempotencyStore.findByTenantIdAndRequestKey(bank(), key);
    if (found.isEmpty()) return null;
    Idempotency existing = found.get();
    if (!existing.digest.equals(digest)) throw error(4);
    return result(existing.txId, existing.result, amount);
  }

  private Account account(String number) {
    var a = accountStore.lockAccount(bank(), number);
    if (a.isEmpty()) throw error(2);
    if (!"ACTIVE".equals(a.get().status)) throw error(3);
    return a.get();
  }

  private boolean blocked(Account a) {
    return a.merchantId != null && merchantStore.activeMerchant(bank(), a.merchantId) != 1;
  }

  @Transactional
  public PaymentResponse transfer(String key, PaymentRequest p, boolean fund) {
    need(fund ? "ADMIN" : "PAY");
    db.lockBank();
    BigDecimal amount = valid(p.amount());
    check("INR".equals(p.currency()) && "INTERNAL_TRANSFER".equals(p.paymentMode()));
    String digest =
        hash(
            uid()
                + "|"
                + fund
                + "|"
                + p.sourceAccount()
                + "|"
                + p.destinationAccount()
                + "|"
                + amount
                + "|"
                + p.currency()
                + "|"
                + p.paymentMode()
                + "|"
                + Optional.ofNullable(p.description()));
    PaymentResponse replay = prior(key, digest, amount);
    if (replay != null) return replay;
    check(!p.sourceAccount().equals(p.destinationAccount()));
    var a = account(p.sourceAccount());
    var b = account(p.destinationAccount());
    if (fund != a.accountType.equals("SYSTEM") || b.accountType.equals("SYSTEM")) throw error(8);
    return process(key, digest, a, b, amount, fund ? "FUND" : "PAYMENT", p.description());
  }

  private PaymentResponse process(
      String key,
      String digest,
      Account a,
      Account b,
      BigDecimal amount,
      String kind,
      String description) {
    long src = a.id, dst = b.id;
    long id =
        transactionStore.save(
                PaymentTransaction.builder()
                    .tenantId(bank())
                    .sourceId(src)
                    .destId(dst)
                    .maker(uid())
                    .kind(kind)
                    .amount(amount)
                    .status("PENDING")
                    .description(description)
                    .createdMs(System.currentTimeMillis())
                    .build())
            .id;
    boolean block = blocked(a) || blocked(b);
    if (block && !kind.equals("PAYMENT")) throw error(3);
    var decision = kind.equals("PAYMENT") ? rules.decide(id, src, amount, block) : RuleAction.ALLOW;
    String status =
        decision == RuleAction.REJECT
            ? "REJECTED"
            : (!kind.equals("FUND") && a.balance.compareTo(amount) < 0)
                ? "FAILED"
                : decision == RuleAction.REVIEW ? "REVIEW" : "SUCCESS";
    finish(id, src, dst, amount, kind, status);
    idempotencyStore.save(
        Idempotency.builder()
            .tenantId(bank())
            .requestKey(key)
            .digest(digest)
            .txId(id)
            .result(status)
            .build());
    return result(id, status, amount);
  }

  private void finish(long id, long src, long dst, BigDecimal amount, String kind, String status) {
    boolean success = status.equals("SUCCESS");
    if (success) ledger.post(id, src, dst, amount);
    transactionStore.finish(status, success ? System.currentTimeMillis() : null, bank(), id);
    if (!status.equals("REVIEW"))
      db.event(
          bank(),
          success
              ? (kind.equals("REFUND") ? "refund.completed" : "payment.success")
              : "payment.failed",
          id);
  }

  private String number(long id) {
    return (String) single(accountStore.accountNumber(bank(), id)).get("ACCOUNT_NO");
  }

  @Transactional
  public PaymentResponse approve(long id, boolean accept) {
    need("CHECK");
    db.lockBank();
    var r = transactionStore.lockReview(bank(), id).orElseThrow(() -> missing());
    if (r.maker == uid()) throw error(8);
    long src = r.sourceId, dst = r.destId;
    BigDecimal amount = r.amount;
    String status = "REJECTED";
    if (accept) {
      var a = account(number(src));
      var b = account(number(dst));
      if (blocked(a) || blocked(b)) throw error(3);
      if (a.balance.compareTo(amount) < 0) throw error(1);
      if (rules.decide(id, src, amount, false) == RuleAction.REJECT) throw error(10);
      status = "SUCCESS";
    }
    transactionStore.recordChecker(uid(), bank(), id);
    finish(id, src, dst, amount, "PAYMENT", status);
    return result(id, status, amount);
  }

  @Transactional
  public PaymentResponse refund(long id, String key, BigDecimal requested) {
    need("PAY");
    db.lockBank();
    BigDecimal amount = valid(requested);
    String digest = hash(uid() + "|refund|" + id + "|" + amount);
    PaymentResponse replay = prior(key, digest, amount);
    if (replay != null) return replay;
    var p = transactionStore.lockPayment(bank(), id).orElseThrow(() -> missing());
    BigDecimal total = p.refunded.add(amount);
    if (!Set.of("SUCCESS", "PARTIALLY_REFUNDED").contains(p.status)
        || total.compareTo(p.amount) > 0) throw error(9);
    var a = account(number(p.destId));
    var b = account(number(p.sourceId));
    var result = process(key, digest, a, b, amount, "REFUND", "Reversal of TXN" + id);
    if ("SUCCESS".equals(result.status())) {
      refundStore.save(
          Refund.builder()
              .tenantId(bank())
              .originalId(id)
              .txId(Long.parseLong(result.transactionId().substring(3)))
              .amount(amount)
              .build());
      transactionStore.recordRefund(
          total, total.compareTo(p.amount) == 0 ? "REFUNDED" : "PARTIALLY_REFUNDED", bank(), id);
    }
    return result;
  }

  public static long parse(String id) {
    return Long.parseLong(id.replaceFirst("^TXN", ""));
  }
}
