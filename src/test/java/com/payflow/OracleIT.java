package com.payflow;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

class OracleIT extends FlowTest {
  static final String credential =
      "Pf9" + UUID.randomUUID().toString().replace("-", "").substring(0, 18);
  static final GenericContainer<?> oracle =
      new GenericContainer<>("gvenzl/oracle-free:23-slim-faststart")
          .withEnv("ORACLE_PASSWORD", "Root9" + UUID.randomUUID().toString().substring(0, 8))
          .withEnv("DB_PASSWORD", credential)
          .withCopyFileToContainer(
              MountableFile.forHostPath("infra/init.sh", 0755),
              "/container-entrypoint-initdb.d/01-payflow.sh")
          .withExposedPorts(1521)
          .waitingFor(Wait.forLogMessage(".*DATABASE IS READY TO USE!.*\\n", 1))
          .withStartupTimeout(Duration.ofMinutes(10));

  @DynamicPropertySource
  static void oracleProperties(DynamicPropertyRegistry r) {
    oracle.start();
    r.add(
        "spring.datasource.url",
        () ->
            "jdbc:oracle:thin:@//"
                + oracle.getHost()
                + ":"
                + oracle.getMappedPort(1521)
                + "/FREEPDB1");
    r.add("spring.datasource.password", () -> credential);
    r.add(
        "spring.datasource.hikari.connection-init-sql",
        () -> "ALTER SESSION SET TIME_ZONE = '+00:00'");
  }

  @AfterAll
  static void stop() {
    oracle.stop();
  }
}
