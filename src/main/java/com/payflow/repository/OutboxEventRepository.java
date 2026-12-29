package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, BankKey> {
  @Query(
      "select e.tenantId as TENANT_ID, e.id as ID from OutboxEvent e where"
          + " e.topic='payment.success' and not exists(select 1 from BankNotification n where"
          + " n.tenantId=e.tenantId and n.eventId=e.id and n.channel='MQ_ACK') order by e.id")
  List<Tuple> awaitingAcknowledgement(org.springframework.data.domain.Pageable page);

  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.topic as TOPIC, x.refId as REF_ID, x.state as"
          + " STATE, x.attempts as ATTEMPTS, x.createdAt as CREATED_AT from OutboxEvent x where"
          + " x.state='NEW' order by x.attempts,x.id")
  List<Tuple> pendingEvents(org.springframework.data.domain.Pageable page);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update OutboxEvent set state='SENT' where tenantId=?1 and id=?2")
  int markSent(long tenantId, long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update OutboxEvent set attempts=attempts+1 where tenantId=?1 and id=?2")
  int incrementAttempts(long tenantId, long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from OutboxEvent x where x.tenantId=?1 and x.id=?2")
  Optional<OutboxEvent> lockEvent(long tenantId, long id);

  @Query("select min(x.id) from OutboxEvent x where x.tenantId=?1")
  long firstEvent(long tenantId);
}
