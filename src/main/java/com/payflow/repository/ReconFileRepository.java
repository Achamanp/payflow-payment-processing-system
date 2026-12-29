package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface ReconFileRepository extends JpaRepository<ReconFile, BankKey> {
  @Query("select x.id as ID from ReconFile x where x.tenantId=?1 and x.id=?2")
  List<Tuple> fileReference(long tenantId, long id);

  @Query(
      "select x.id as ID, x.businessDay as BUSINESS_DAY, x.state as STATE, x.createdAt as"
          + " CREATED_AT from ReconFile x where x.tenantId=?1")
  List<Tuple> fileHistory(long tenantId);

  @Query(
      "select x.id as ID from ReconFile x where x.tenantId=?1 and x.digest=?2 and x.businessDay=?3")
  List<Tuple> matchingFile(long tenantId, String digest, String businessDay);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from ReconFile x where x.tenantId=?1 and x.id=?2")
  Optional<ReconFile> lockFile(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update ReconFile set state='DONE' where tenantId=?1 and id=?2")
  int complete(long tenantId, long id);
}
