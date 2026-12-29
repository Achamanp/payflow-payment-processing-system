package com.payflow.integration;

import static com.payflow.repository.DatabaseRepository.*;

import com.ibm.mq.jakarta.jms.MQQueueConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;
import com.payflow.entity.*;
import com.payflow.repository.*;
import jakarta.jms.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "pf.mq",
    havingValue = "true")
public class MockBank {

  private final BankNotificationRepository notificationStore;
  private final OutboxEventRepository outboxEventStore;

  @Value("${MQ_HOST:localhost}")
  String host;

  @Value("${MQ_USER:app}")
  String user;

  @Value("${MQ_PASSWORD}")
  String password;

  @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 10000)
  public void exchange() throws JMSException {
    var f = new MQQueueConnectionFactory();
    f.setHostName(host);
    f.setPort(1414);
    f.setQueueManager("QM1");
    f.setChannel("DEV.APP.SVRCONN");
    f.setTransportType(WMQConstants.WMQ_CM_CLIENT);
    try (var ctx = f.createContext(user, password, JMSContext.SESSION_TRANSACTED)) {
      var request = ctx.createQueue("DEV.QUEUE.1");
      var response = ctx.createQueue("DEV.QUEUE.2");
      try (var input = ctx.createConsumer(request);
          var output = ctx.createConsumer(response)) {
        for (var event :
            records(
                outboxEventStore.awaitingAcknowledgement(
                    org.springframework.data.domain.PageRequest.of(0, 10)))) {
          String ref = n(event, "TENANT_ID") + ":" + n(event, "ID");
          ctx.createProducer().send(request, ref);
          ctx.commit();
        }
        for (int i = 0; i < 25; i++) {
          String ref = input.receiveBody(String.class, 150);
          if (ref == null) break;
          ctx.createProducer().send(response, ref + ":ACK");
          ctx.commit();
        }
        for (int i = 0; i < 25; i++) {
          String ack = output.receiveBody(String.class, 150);
          if (ack == null) break;
          String[] p = ack.split(":");
          if (p.length == 3 && "ACK".equals(p[2])) {
            try {
              notificationStore.save(
                  BankNotification.builder()
                      .tenantId(Long.parseLong(p[0]))
                      .eventId(Long.parseLong(p[1]))
                      .channel("MQ_ACK")
                      .build());
            } catch (org.springframework.dao.DataIntegrityViolationException ex) {
              if (!notificationStore.existsByTenantIdAndEventIdAndChannel(
                  Long.parseLong(p[0]), Long.parseLong(p[1]), "MQ_ACK")) throw ex;
            }
          }
          ctx.commit();
        }
      }
    }
  }
}
