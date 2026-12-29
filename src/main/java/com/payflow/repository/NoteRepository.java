package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface NoteRepository extends JpaRepository<Note, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.caseId as CASE_ID, x.author as AUTHOR,"
          + " x.comments as COMMENTS, x.evidence as EVIDENCE, x.createdAt as CREATED_AT from Note x"
          + " where x.tenantId=?1 and x.caseId=?2")
  List<Tuple> notes(long tenantId, long caseId);
}
