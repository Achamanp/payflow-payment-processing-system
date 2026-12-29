package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class WebhookController {

  private final WebhookRepository webhookStore;
  private final WebhookDeliveryRepository webhookDeliveryStore;

  @Value("${WEBHOOK_URL:}")
  String allowed;

  @Value("${WEBHOOK_SECRET:}")
  String secret;

  @Value("${pf.jobs}")
  boolean enabled;

  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

  @PostMapping
  Object register() {
    need("ADMIN");
    check(allowed.startsWith("https://") && secret.length() >= 32);
    webhookStore.save(Webhook.builder().tenantId(bank()).endpoint(allowed).build());
    return true;
  }

  @GetMapping
  Object history() {
    need("READ");
    return records(webhookDeliveryStore.deliveryHistory(bank()));
  }

  private String sign(long t, String body) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return HexFormat.of().formatHex(mac.doFinal((t + "." + body).getBytes(StandardCharsets.UTF_8)));
  }

  @PostMapping("/verify")
  Object verify(@RequestBody String body, @RequestHeader("X-Signature") String sig)
      throws Exception {
    need("ADMIN");
    check(secret.length() >= 32);
    return java.security.MessageDigest.isEqual(
        HexFormat.of().parseHex(sign(bank(), body)), HexFormat.of().parseHex(sig));
  }

  @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 15000)
  public void send() {
    if (!enabled || secret.length() < 32 || !allowed.startsWith("https://")) return;
    for (var row :
        records(
            webhookDeliveryStore.pendingDeliveries(
                allowed, org.springframework.data.domain.PageRequest.of(0, 30)))) {
      long t = n(row, "TENANT_ID");
      boolean ok = false;
      try {
        String body =
            "{\"tenantId\":"
                + t
                + ",\"eventId\":"
                + n(row, "EVENT_ID")
                + ",\"topic\":\""
                + row.get("TOPIC")
                + "\",\"reference\":"
                + n(row, "REF_ID")
                + "}";
        var request =
            HttpRequest.newBuilder(URI.create(allowed))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("X-Signature", sign(t, body))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        ok = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() / 100 == 2;
      } catch (Exception ignored) {
      }
      webhookDeliveryStore.recordAttempt(
          ok ? "SENT" : n(row, "ATTEMPTS") >= 4 ? "FAILED" : "NEW", t, n(row, "ID"));
    }
  }
}
