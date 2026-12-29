package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select t from Tenant t where t.id=?1 and t.status='ACTIVE'")
  Optional<Tenant> lockActive(long tenantId);

  @Query("select x.id as ID from Tenant x where x.tenantCode=?1 and x.status='ACTIVE'")
  List<Tuple> activeBank(String tenantCode);

  @Query(
      "select x.id as ID, x.timeZone as TIME_ZONE from Tenant x where x.status='ACTIVE' and"
          + " x.tenantCode<>'PLATFORM'")
  List<Tuple> activeBanks();

  @Query("select x.id as ID from Tenant x where x.tenantCode=?1")
  List<Tuple> bankIds(String tenantCode);

  @Query("select x.timeZone as TIME_ZONE from Tenant x where x.id=?1")
  List<Tuple> zone(long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update Tenant set version=version+1 where id=?1")
  int invalidateRules(long id);

  @Query("select x.version from Tenant x where x.id=?1")
  long revision(long id);
}
