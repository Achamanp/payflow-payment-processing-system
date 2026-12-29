package com.payflow.repository;

import com.payflow.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface JournalLineRepository extends JpaRepository<JournalLine, BankKey> {
  @Query(
      "select count(l) from JournalLine l where l.tenantId=?1 and l.entryId=?2 group by l.entryId"
          + " having sum(case when l.direction='DEBIT' then l.amount else -l.amount end)=0")
  long balancedLines(long tenantId, long entryId);

  @Query("select count(*) from JournalLine x where x.tenantId=?1")
  long lineCount(long tenantId);
}
