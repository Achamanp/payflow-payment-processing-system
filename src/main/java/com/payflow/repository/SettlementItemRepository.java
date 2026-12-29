package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface SettlementItemRepository extends JpaRepository<SettlementItem, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.batchId as BATCH_ID, x.txId as TX_ID from"
          + " SettlementItem x where x.tenantId=?1 and x.batchId=?2")
  List<Tuple> items(long tenantId, long batchId);
}
