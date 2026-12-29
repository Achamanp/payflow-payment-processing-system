package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, BankKey> {
  @Query(
      "select j.txId as TX_ID, l.tenantId as TENANT_ID, l.id as ID, l.entryId as ENTRY_ID,"
          + " l.accountId as ACCOUNT_ID, l.direction as DIRECTION, l.amount as AMOUNT from"
          + " JournalEntry j join JournalLine l on l.tenantId=j.tenantId and l.entryId=j.id where"
          + " j.tenantId=?1 order by l.id")
  List<Tuple> ledger(long tenantId);
}
