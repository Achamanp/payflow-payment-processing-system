package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface AuditLogRepository extends JpaRepository<AuditLog, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.actor as ACTOR, x.activity as ACTIVITY,"
          + " x.traceId as TRACE_ID, x.createdAt as CREATED_AT from AuditLog x where x.tenantId=?1"
          + " order by x.id desc")
  List<Tuple> auditTrail(long tenantId);
}
