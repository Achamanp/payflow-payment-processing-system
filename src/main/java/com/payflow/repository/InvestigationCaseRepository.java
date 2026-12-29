package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface InvestigationCaseRepository extends JpaRepository<InvestigationCase, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.alertId as ALERT_ID, x.status as STATUS from"
          + " InvestigationCase x where x.tenantId=?1")
  List<Tuple> cases(long tenantId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from InvestigationCase x where x.tenantId=?1 and x.id=?2 and x.status='OPEN'")
  Optional<InvestigationCase> lockOpen(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query(
      "update InvestigationCase set status='CLOSED' where tenantId=?1 and id=?2 and status='OPEN'")
  int closeCase(long tenantId, long id);
}
