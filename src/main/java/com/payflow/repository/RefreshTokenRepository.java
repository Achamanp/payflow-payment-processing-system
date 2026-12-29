package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.userId as USER_ID from RefreshToken x where x.digest=?1"
          + " and x.expiresAt>?2")
  List<Tuple> validToken(String digest, long expiresAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("delete from RefreshToken where tenantId=?1 and digest=?2")
  int consume(long tenantId, String digest);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("delete from RefreshToken where tenantId=?1 and userId=?2")
  int revokeAll(long tenantId, long userId);
}
