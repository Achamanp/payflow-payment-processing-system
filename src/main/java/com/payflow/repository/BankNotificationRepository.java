package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BankNotificationRepository extends JpaRepository<BankNotification, BankKey> {
  @Query(
      "select n.tenantId as TENANT_ID, n.id as ID, n.eventId as EVENT_ID, n.channel as CHANNEL,"
          + " n.createdAt as CREATED_AT, e.topic as TOPIC, e.refId as REF_ID from BankNotification"
          + " n join OutboxEvent e on e.tenantId=n.tenantId and e.id=n.eventId where n.tenantId=?1")
  List<Tuple> inbox(long tenantId);

  @Query(
      "select count(*) from BankNotification x where x.tenantId=?1 and x.eventId=?2 and"
          + " x.channel='INBOX'")
  long processed(long tenantId, long eventId);

  @Query("select count(*) from BankNotification x where x.tenantId=?1")
  long messageCount(long tenantId);

  boolean existsByTenantIdAndEventIdAndChannel(long tenantId, long eventId, String channel);
}
