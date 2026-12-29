package com.payflow.scheduler;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {
  private final OutboxEventRepository outboxEventStore;
  private final NotificationService inbox;
  private final KafkaTemplate<String, String> kafka;

  @Value("${pf.integrations}")
  boolean remote;

  @Value("${pf.jobs}")
  boolean enabled;

  @Scheduled(fixedDelay = 3000)
  public void dispatch() {
    if (!enabled) return;
    for (var e :
        records(
            outboxEventStore.pendingEvents(
                org.springframework.data.domain.PageRequest.of(0, 50)))) {
      long t = n(e, "TENANT_ID"), id = n(e, "ID");
      String message = t + ":" + id;
      try {
        if (remote)
          kafka
              .send("" + e.get("TOPIC"), message, message)
              .get(20, java.util.concurrent.TimeUnit.SECONDS);
        else inbox.accept(message);
        outboxEventStore.markSent(t, id);
      } catch (Exception x) {
        outboxEventStore.incrementAttempts(t, id);
        break;
      }
    }
  }
}
