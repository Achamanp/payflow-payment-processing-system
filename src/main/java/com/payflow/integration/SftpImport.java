package com.payflow.integration;

import static com.payflow.repository.DatabaseRepository.*;

import com.jcraft.jsch.*;
import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.scheduler.BatchScheduler;
import com.payflow.service.ReconciliationService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "pf.sftp",
    havingValue = "true")
public class SftpImport {
  private final ReconFileRepository reconFileStore;
  private final TenantRepository tenantStore;
  private final ReconciliationService recon;
  private final BatchScheduler jobs;

  @Value("${SFTP_HOST}")
  String host;

  @Value("${SFTP_PORT:22}")
  int port;

  @Value("${SFTP_USER}")
  String user;

  @Value("${SFTP_PASSWORD}")
  String password;

  @Value("${SFTP_KNOWN_HOSTS}")
  String hosts;

  @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 60000)
  public void poll() throws Exception {
    JSch j = new JSch();
    j.setKnownHosts(hosts);
    Session s = j.getSession(user, host, port);
    s.setPassword(password);
    s.setConfig("StrictHostKeyChecking", "yes");
    s.setTimeout(15000);
    s.connect(10000);
    try {
      ChannelSftp client = (ChannelSftp) s.openChannel("sftp");
      client.connect(10000);
      for (ChannelSftp.LsEntry e : client.ls("inbox")) {
        String file = e.getFilename();
        if (!file.matches("[A-Z0-9_]{2,30}-[0-9]{4}-[0-9]{2}-[0-9]{2}[.]csv")) continue;
        try {
          String code = file.substring(0, file.length() - 15);
          LocalDate day = LocalDate.parse(file.substring(code.length() + 1, file.length() - 4));
          long t = n(single(tenantStore.activeBank(code)), "ID");
          try (var in = client.get("inbox/" + file)) {
            byte[] bytes = in.readNBytes(1000001);
            check(bytes.length <= 1000000);
            String csv = new String(bytes, StandardCharsets.UTF_8);
            var existing =
                records(
                    reconFileStore.matchingFile(
                        t, hash(csv.strip().replace("\r", "")), day.toString()));
            long id =
                existing.isEmpty() ? recon.receive(t, day, csv) : n(existing.getFirst(), "ID");
            if (Set.of("COMPLETED", "ALREADY_COMPLETED").contains(jobs.run(t, null, id)))
              client.rename("inbox/" + file, "inbox/" + file + ".done");
          }
        } catch (Exception ex) {
          org.slf4j.LoggerFactory.getLogger(getClass()).warn("Import failed for {}", file);
        }
      }
    } finally {
      s.disconnect();
    }
  }
}
