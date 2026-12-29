package com.payflow;

import static com.payflow.repository.DatabaseRepository.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.*;
import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.service.NotificationService;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "pf.bootstrap=${test.credential}")
@ActiveProfiles("test")
@AutoConfigureMockMvc(
    print = org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint.NONE)
class FlowTest {
  @Autowired org.springframework.transaction.support.TransactionTemplate tx;
  @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;
  @Autowired AccountRepository accountStore;
  @Autowired JournalLineRepository journalLineStore;
  @Autowired BankNotificationRepository notificationStore;
  @Autowired OutboxEventRepository outboxEventStore;
  @Autowired ReconResultRepository reconResultStore;
  @Autowired RefundRepository refundStore;
  @Autowired SettlementRepository settlementStore;
  @Autowired PaymentTransactionRepository transactionStore;
  static final String password = UUID.randomUUID().toString();

  @org.springframework.test.context.DynamicPropertySource
  static void props(org.springframework.test.context.DynamicPropertyRegistry r) {
    r.add("test.credential", () -> password);
  }

  @Autowired NotificationService inbox;
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  String token;

  JsonNode postTo(String url, Object body, String key, int expected) throws Exception {
    var req =
        post("/api/v1/" + url)
            .contentType(body instanceof String ? "text/csv" : "application/json")
            .content(body instanceof String s ? s : json.writeValueAsString(body));
    if (token != null) req.header("Authorization", "Bearer " + token);
    if (key != null) req.header("Idempotency-Key", key);
    var res = mvc.perform(req).andReturn().getResponse();
    assertEquals(expected, res.getStatus(), res.getContentAsString());
    return json.readTree(res.getContentAsString()).path(expected == 200 ? "data" : "errorCode");
  }

  JsonNode call(String url, Object body) throws Exception {
    return postTo(url, body, null, 200);
  }

  JsonNode login(String bank, String username) throws Exception {
    token = null;
    var auth =
        call("auth/login", Map.of("username", username, "password", password, "tenantCode", bank));
    token = auth.get("accessToken").asText();
    return auth;
  }

  Map<String, Object> pay(String a, String b, int amount) {
    return Map.of(
        "sourceAccount",
        a,
        "destinationAccount",
        b,
        "amount",
        amount,
        "currency",
        "INR",
        "paymentMode",
        "INTERNAL_TRANSFER");
  }

  @Test
  void bankLifecycle() throws Exception {
    assertEquals(200, mvc.perform(get("/actuator/health")).andReturn().getResponse().getStatus());
    assertEquals(401, mvc.perform(get("/api/v1/accounts")).andReturn().getResponse().getStatus());
    var refresh = Map.of("refreshToken", login("PLATFORM", "admin").get("refreshToken").asText());
    token = null;
    var access = call("auth/refresh", refresh);
    postTo("auth/refresh", refresh, null, 401);
    token = access.get("accessToken").asText();
    long t = 0;
    for (String bank : List.of("SBI", "HDFC"))
      t =
          call(
                  "tenants",
                  Map.of(
                      "tenantCode",
                      bank,
                      "tenantName",
                      bank,
                      "timeZone",
                      "UTC",
                      "adminPassword",
                      password))
              .get("id")
              .asLong();
    login("HDFC", "admin");
    var customer = call("customers", Map.of("name", "A"));
    var merchant = call("merchants", Map.of("name", "B"));
    var a =
        call("accounts", Map.of("customerId", customer.get("id"))).get("accountNumber").asText();
    var b =
        call("accounts", Map.of("merchantId", merchant.get("id"))).get("accountNumber").asText();
    postTo("accounts/fund", Map.of("destinationAccount", a, "amount", 10000), "seed", 200);
    String id = postTo("payments", pay(a, b, 2500), "one", 200).get("transactionId").asText();
    assertEquals(id, postTo("payments", pay(a, b, 2500), "one", 200).get("transactionId").asText());
    assertEquals("PF1004", postTo("payments", pay(a, b, 2501), "one", 409).asText());
    assertEquals("PF1001", postTo("payments", pay(a, b, 9999), "two", 422).asText());
    String refund = "payments/" + id + "/refunds";
    postTo(refund, Map.of("amount", 1000), "r", 200);
    postTo(refund, Map.of("amount", 1000), "r", 200);
    assertEquals("PF1009", postTo(refund, Map.of("amount", 1501), "r2", 422).asText());
    assertEquals(8500, accountStore.balance(t, a).longValueExact());
    assertEquals(6, journalLineStore.lineCount(t));
    var rule =
        call(
            "rules",
            Map.of(
                "ruleName",
                "review",
                "field",
                "AMOUNT",
                "operator",
                "GREATER_THAN",
                "value",
                "500",
                "action",
                "REVIEW",
                "priority",
                1,
                "active",
                true));
    assertEquals(
        200,
        mvc.perform(
                put("/api/v1/rules/" + rule.get("id").asText())
                    .header("Authorization", "Bearer " + token)
                    .contentType("application/json")
                    .content(
                        json.writeValueAsString(
                            Map.of(
                                "ruleName",
                                "Review updated",
                                "field",
                                "AMOUNT",
                                "operator",
                                "GREATER_THAN",
                                "value",
                                "550",
                                "action",
                                "REVIEW",
                                "priority",
                                2,
                                "active",
                                true))))
            .andReturn()
            .getResponse()
            .getStatus());
    var review = postTo("payments", pay(a, b, 600), "three", 200);
    assertEquals("REVIEW", review.get("status").asText());
    var alerts =
        json.readTree(
                mvc.perform(get("/api/v1/alerts").header("Authorization", "Bearer " + token))
                    .andReturn()
                    .getResponse()
                    .getContentAsString())
            .get("data");
    var investigation = call("alerts/" + alerts.get(0).get("ID").asText() + "/cases", Map.of());
    var casePath = "cases/" + investigation.get("id").asText();
    call(casePath + "/notes", Map.of("comments", "Reviewed", "evidence", "ref-1"));
    call(casePath + "/close", Map.of());
    String approve = "payments/" + review.get("transactionId").asText() + "/approve";
    postTo(approve, Map.of(), null, 403);
    call("users", Map.of("username", "checker", "password", password, "role", "CHECKER"));
    login("HDFC", "checker");
    assertEquals("SUCCESS", call(approve, Map.of()).get("status").asText());
    login("HDFC", "admin");
    assertEquals(
        200,
        mvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
            .andReturn()
            .getResponse()
            .getStatus());
    String csv =
        "transaction_id,amount,status\n" + id + ",2500,PARTIALLY_REFUNDED\nTXN99999,99,SUCCESS";
    String path = "reconciliation?day=" + LocalDate.now(ZoneOffset.UTC);
    assertEquals("COMPLETED", call(path, csv).get("status").asText());
    postTo(path, csv, null, 409);
    assertEquals(3, reconResultStore.resultKinds(t));
    long bankUnderTest = t;
    tx.executeWithoutResult(
        status ->
            em.createQuery(
                    "update PaymentTransaction p set p.postedMs=p.postedMs-86400000 where"
                        + " p.tenantId=:tenant and p.postedMs is not null")
                .setParameter("tenant", bankUnderTest)
                .executeUpdate());
    String job = "settlements?day=" + LocalDate.now(ZoneOffset.UTC).minusDays(1);
    assertEquals("COMPLETED", call(job, Map.of()).get("status").asText());
    assertEquals("ALREADY_COMPLETED", call(job, Map.of()).get("status").asText());
    assertEquals(2038, settlementStore.netAmount(t).longValueExact());
    long event = outboxEventStore.firstEvent(t);
    inbox.accept(t + ":" + event);
    inbox.accept(t + ":" + event);
    assertEquals(1, notificationStore.messageCount(t));
    login("SBI", "admin");
    assertEquals("PF1002", postTo("payments", pay(a, b, 1), "one", 404).asText());
    assertEquals(
        0,
        json.readTree(
                mvc.perform(
                        get("/api/v1/transactions")
                            .header("Authorization", "Bearer " + token)
                            .header("X-Tenant-Id", t))
                    .andReturn()
                    .getResponse()
                    .getContentAsString())
            .get("data")
            .get("total")
            .asInt());
    postTo("accounts", Map.of("customerId", customer.get("id")), null, 409);
  }

  @Test
  void concurrentDebitAndRefund() throws Exception {
    login("PLATFORM", "admin");
    long tenant =
        call(
                "tenants",
                Map.of(
                    "tenantCode",
                    "RACE",
                    "tenantName",
                    "Concurrency",
                    "timeZone",
                    "UTC",
                    "adminPassword",
                    password))
            .get("id")
            .asLong();
    login("RACE", "admin");
    var owner = call("customers", Map.of("name", "C"));
    String a =
        call("accounts", Map.of("customerId", owner.get("id"))).get("accountNumber").asText();
    String b =
        call("accounts", Map.of("customerId", owner.get("id"))).get("accountNumber").asText();
    postTo("accounts/fund", Map.of("destinationAccount", a, "amount", 100), "fund", 200);
    race("payments", pay(a, b, 80));
    assertEquals(20, accountStore.balance(tenant, a).longValueExact());
    long id = transactionStore.successfulPayment(tenant);
    race("payments/TXN" + id + "/refunds", Map.of("amount", 60));
    assertEquals(80, accountStore.balance(tenant, a).longValueExact());
    assertEquals(1, refundStore.refundCount(tenant));
  }

  private void race(String url, Object body) throws Exception {
    var latch = new java.util.concurrent.CyclicBarrier(2);
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
      java.util.concurrent.Callable<Integer> task =
          () -> {
            latch.await(10, java.util.concurrent.TimeUnit.SECONDS);
            return mvc.perform(
                    post("/api/v1/" + url)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType("application/json")
                        .content(json.writeValueAsString(body)))
                .andReturn()
                .getResponse()
                .getStatus();
          };
      var left = pool.submit(task);
      var right = pool.submit(task);
      assertEquals(
          List.of(200, 422), java.util.stream.Stream.of(left.get(), right.get()).sorted().toList());
    }
  }

  @Test
  void lockoutAndLogout() throws Exception {
    login("PLATFORM", "admin");
    call(
        "tenants",
        Map.of(
            "tenantCode",
            "LOCK",
            "tenantName",
            "Lock test",
            "timeZone",
            "UTC",
            "adminPassword",
            password));
    login("LOCK", "admin");
    call("auth/logout", Map.of());
    assertEquals(
        401,
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
            .andReturn()
            .getResponse()
            .getStatus());
    token = null;
    for (int i = 0; i < 6; i++)
      postTo(
          "auth/login",
          Map.of(
              "username",
              "admin",
              "tenantCode",
              "LOCK",
              "password",
              i == 5 ? password : UUID.randomUUID().toString()),
          null,
          401);
  }

  @Autowired CustomerRepository customers;
  @Autowired TenantRepository banks;

  @Test
  @org.springframework.transaction.annotation.Transactional
  void repositoryCrudRoundTrip() {
    long tenant = banks.findAll().getFirst().id;
    Customer created =
        customers.saveAndFlush(Customer.builder().tenantId(tenant).name("One").build());
    BankKey key = created.getId();
    assertNotNull(key.getId());
    em.clear();
    assertTrue(customers.findById(new BankKey(-1L, key.getId())).isEmpty());
    Customer loaded = customers.findById(key).orElseThrow();
    assertEquals("One", loaded.name);
    loaded.name = "Two";
    customers.flush();
    em.clear();
    assertEquals("Two", customers.findById(key).orElseThrow().name);
    customers.deleteById(key);
    customers.flush();
    em.clear();
    assertFalse(customers.existsById(key));
  }
}
