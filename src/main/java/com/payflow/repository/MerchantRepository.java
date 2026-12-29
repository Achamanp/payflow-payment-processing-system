package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface MerchantRepository extends JpaRepository<Merchant, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.name as NAME, x.status as STATUS from Merchant"
          + " x where x.tenantId=?1")
  List<Tuple> merchants(long tenantId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update Merchant set status=?1 where tenantId=?2 and id=?3")
  int changeStatus(String status, long tenantId, long id);

  @Query("select count(*) from Merchant x where x.tenantId=?1 and x.id=?2 and x.status='ACTIVE'")
  long activeMerchant(long tenantId, long id);
}
