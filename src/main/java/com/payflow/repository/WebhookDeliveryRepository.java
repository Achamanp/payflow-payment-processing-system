package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.eventId as EVENT_ID, x.hookId as HOOK_ID,"
          + " x.status as STATUS, x.attempts as ATTEMPTS from WebhookDelivery x where"
          + " x.tenantId=?1")
  List<Tuple> deliveryHistory(long tenantId);

  @Query(
      "select d.id as ID, d.tenantId as TENANT_ID, d.eventId as EVENT_ID, d.attempts as ATTEMPTS,"
          + " e.topic as TOPIC, e.refId as REF_ID from WebhookDelivery d join OutboxEvent e on"
          + " e.tenantId=d.tenantId and e.id=d.eventId join Webhook w on w.tenantId=d.tenantId and"
          + " w.id=d.hookId where d.status='NEW' and w.endpoint=?1")
  List<Tuple> pendingDeliveries(String endpoint, org.springframework.data.domain.Pageable page);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update WebhookDelivery set attempts=attempts+1,status=?1 where tenantId=?2 and id=?3")
  int recordAttempt(String status, long tenantId, long id);
}
