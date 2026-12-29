package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface AlertRepository extends JpaRepository<Alert, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.txId as TX_ID, x.decision as DECISION from"
          + " Alert x where x.tenantId=?1")
  List<Tuple> alerts(long tenantId);
}
