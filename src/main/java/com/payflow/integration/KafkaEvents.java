package com.payflow.integration;

import com.payflow.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.*;

@Configuration
@RequiredArgsConstructor
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "pf.integrations",
    havingValue = "true")
public class KafkaEvents {
  private final NotificationService inbox;

  @Bean
  CommonErrorHandler retry(KafkaTemplate<String, String> template) {
    var recover =
        new DeadLetterPublishingRecoverer(
            template,
            (record, ex) -> new org.apache.kafka.common.TopicPartition("payment.dlt", -1));
    recover.setFailIfSendResultIsError(true);
    return new DefaultErrorHandler(
        recover, new org.springframework.util.backoff.FixedBackOff(1500, 3));
  }

  @org.springframework.kafka.annotation.KafkaListener(
      topics = {
        "payment.success",
        "payment.failed",
        "refund.completed",
        "transaction.alert",
        "settlement.completed"
      },
      groupId = "payflow-inbox")
  public void receive(String message) {
    inbox.accept(message);
  }
}
