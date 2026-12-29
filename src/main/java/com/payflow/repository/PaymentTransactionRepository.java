package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, BankKey> {
  @Query(
      "select x.kind as KIND, x.status as STATUS, count(*) as TX_COUNT, sum(amount) as TOTAL from"
          + " PaymentTransaction x where x.tenantId=?1 group by x.kind,x.status")
  List<Tuple> dashboard(long tenantId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update PaymentTransaction set status=?1,postedMs=?2 where tenantId=?3 and id=?4")
  int finish(String status, Long postedMs, long tenantId, long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from PaymentTransaction x where x.tenantId=?1 and x.id=?2 and x.status='REVIEW'")
  Optional<PaymentTransaction> lockReview(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update PaymentTransaction set checkerId=?1 where tenantId=?2 and id=?3")
  int recordChecker(long checkerId, long tenantId, long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from PaymentTransaction x where x.tenantId=?1 and x.id=?2 and x.kind='PAYMENT'")
  Optional<PaymentTransaction> lockPayment(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update PaymentTransaction set refunded=?1,status=?2 where tenantId=?3 and id=?4")
  int recordRefund(BigDecimal refunded, String status, long tenantId, long id);

  @Query(
      "select x.id as ID, x.amount as AMOUNT, x.status as STATUS from PaymentTransaction x where"
          + " x.tenantId=?1 and x.kind='PAYMENT' and x.createdMs>=?2 and x.createdMs<?3")
  List<Tuple> dailyPayments(long tenantId, long startMs, long endMs);

  @Query(
      "select count(*) from PaymentTransaction x where x.tenantId=?1 and x.sourceId=?2 and"
          + " x.kind='PAYMENT' and x.createdMs>=?3")
  long recentPayments(long tenantId, long sourceId, long startMs);

  @Query(
      "select coalesce(sum(x.amount),0) from PaymentTransaction x where x.tenantId=?1 and"
          + " x.sourceId=?2 and x.kind='PAYMENT' and x.postedMs>=?3")
  BigDecimal dailyTotal(long tenantId, long sourceId, long postedMs);

  @Query(
      "select a.merchantId as MERCHANT_ID, t.id as ID, t.kind as KIND, t.amount as AMOUNT from"
          + " PaymentTransaction t join Account a on a.tenantId=t.tenantId and a.id=case when"
          + " t.kind='REFUND' then t.sourceId else t.destId end where t.tenantId=?1 and"
          + " a.merchantId is not null and t.kind in ('PAYMENT','REFUND') and t.postedMs<?2 and not"
          + " exists (select 1 from SettlementItem s where s.tenantId=t.tenantId and s.txId=t.id)")
  List<Tuple> unsettled(long tenantId, long postedMs);

  @Query(
      "select x.id from PaymentTransaction x where x.tenantId=?1 and x.kind='PAYMENT' and"
          + " x.status='SUCCESS'")
  long successfulPayment(long tenantId);
}
