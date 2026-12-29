package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface AccountRepository extends JpaRepository<Account, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.accountNo as ACCOUNT_NO, x.customerId as"
          + " CUSTOMER_ID, x.merchantId as MERCHANT_ID, x.accountType as ACCOUNT_TYPE, x.balance as"
          + " BALANCE, x.currency as CURRENCY, x.status as STATUS, x.version as VERSION,"
          + " x.createdAt as CREATED_AT, x.updatedAt as UPDATED_AT from Account x where"
          + " x.tenantId=?1 order by x.id")
  List<Tuple> balances(long tenantId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query(
      "update Account set status=?1,version=version+1,updatedAt=?2 where tenantId=?3 and"
          + " accountNo=?4 and accountType<>'SYSTEM'")
  int changeStatus(String status, java.time.OffsetDateTime now, long tenantId, String accountNo);

  @Query("select x.id from Account x where x.tenantId=?1 and x.merchantId=?2")
  List<Long> merchantAccounts(long tenantId, long merchantId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from Account x where x.tenantId=?1 and x.accountNo=?2")
  Optional<Account> lockAccount(long tenantId, String number);

  @Query("select x.accountNo as ACCOUNT_NO from Account x where x.tenantId=?1 and x.id=?2")
  List<Tuple> accountNumber(long tenantId, long id);

  @Query("select x.balance from Account x where x.tenantId=?1 and x.accountNo=?2")
  BigDecimal balance(long tenantId, String accountNo);
}
