package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface BankUserRepository extends JpaRepository<BankUser, BankKey> {
  @Query(
      "select u.id as ID, u.username as USERNAME, u.status as STATUS, u.merchantId as MERCHANT_ID,"
          + " r.roleName as ROLE_NAME from BankUser u join UserRole r on r.tenantId=u.tenantId and"
          + " r.userId=u.id where u.tenantId=?1")
  List<Tuple> users(long tenantId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update BankUser set status=?1 where tenantId=?2 and id=?3")
  int changeStatus(String status, long tenantId, long id);

  @Query(
      "select u.tenantId as TENANT_ID, u.id as ID, u.username as USERNAME, u.passwordHash as"
          + " PASSWORD_HASH, u.status as STATUS, u.failures as FAILURES, u.lockUntil as LOCK_UNTIL,"
          + " u.rev as REV, u.merchantId as MERCHANT_ID, r.roleName as ROLE_NAME, b.status as"
          + " BANK_STATUS from BankUser u join UserRole r on r.tenantId=u.tenantId and"
          + " r.userId=u.id join Tenant b on b.id=u.tenantId where u.tenantId=?1 and u.id=?2")
  List<Tuple> credentials(long tenantId, long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from BankUser x where x.tenantId=?1 and x.username=?2")
  Optional<BankUser> lockLogin(long tenantId, String username);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update BankUser set failures=?1,lockUntil=?2 where tenantId=?3 and id=?4")
  int failedLogin(long failures, long lockUntil, long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update BankUser set failures=0, lockUntil=0 where tenantId=?1 and id=?2")
  int resetAttempts(long tenantId, long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from BankUser x where x.tenantId=?1 and x.id=?2")
  Optional<BankUser> lockUser(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update BankUser set rev=rev+1 where tenantId=?1 and id=?2")
  int revoke(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update BankUser set passwordHash=?1 where tenantId=?2 and id=?3")
  int changePassword(String passwordHash, long tenantId, long id);
}
