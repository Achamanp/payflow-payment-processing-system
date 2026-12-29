package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface PaymentRuleRepository extends JpaRepository<PaymentRule, BankKey> {
  Optional<PaymentRule> findByTenantIdAndId(long tenantId, long id);

  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.name as NAME, x.fieldName as FIELD_NAME, x.op"
          + " as OP, x.limitValue as LIMIT_VALUE, x.decision as DECISION, x.priorityNo as"
          + " PRIORITY_NO, x.active as ACTIVE from PaymentRule x where x.tenantId=?1")
  List<Tuple> rules(long tenantId);

  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.name as NAME, x.fieldName as FIELD_NAME, x.op"
          + " as OP, x.limitValue as LIMIT_VALUE, x.decision as DECISION, x.priorityNo as"
          + " PRIORITY_NO, x.active as ACTIVE from PaymentRule x where x.tenantId=?1 and x.active=1"
          + " order by x.priorityNo,x.id")
  List<Tuple> enabledRules(long tenantId);
}
