package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

  private final AuditLogRepository auditLogStore;
  private final BankNotificationRepository notificationStore;
  private final OutboxEventRepository outboxEventStore;
  private final WebhookRepository webhookStore;
  private final WebhookDeliveryRepository webhookDeliveryStore;

  @Transactional
  public void accept(String message) {
    String[] p = message.split(":");
    long t = Long.parseLong(p[0]), id = Long.parseLong(p[1]);
    var e = outboxEventStore.lockEvent(t, id).orElseThrow(() -> missing());
    if (notificationStore.processed(t, id) > 0) return;
    notificationStore.save(
        BankNotification.builder().tenantId(t).eventId(id).channel("INBOX").build());
    auditLogStore.save(
        AuditLog.builder().tenantId(t).actor("SYSTEM").activity(e.topic).traceId(message).build());
    for (var hook : records(webhookStore.registeredHooks(t)))
      webhookDeliveryStore.save(
          WebhookDelivery.builder()
              .tenantId(t)
              .eventId(id)
              .hookId(n(hook, "ID"))
              .status("NEW")
              .build());
  }
}
