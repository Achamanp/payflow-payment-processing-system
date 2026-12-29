package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface RuleExecutionRepository extends JpaRepository<RuleExecution, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.ruleId as RULE_ID, x.txId as TX_ID, x.result"
          + " as RESULT from RuleExecution x where x.tenantId=?1")
  List<Tuple> executions(long tenantId);
}
