package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface ReconResultRepository extends JpaRepository<ReconResult, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.fileId as FILE_ID, x.externalId as"
          + " EXTERNAL_ID, x.result as RESULT, x.notes as NOTES from ReconResult x where"
          + " x.tenantId=?1 and x.fileId=?2")
  List<Tuple> results(long tenantId, long fileId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update ReconResult set notes=?1 where tenantId=?2 and id=?3")
  int annotate(String notes, long tenantId, long id);

  @Query("select count(distinct x.result) from ReconResult x where x.tenantId=?1")
  long resultKinds(long tenantId);
}
