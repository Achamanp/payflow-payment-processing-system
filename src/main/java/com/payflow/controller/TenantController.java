package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.CreateTenantRequest;
import com.payflow.dto.request.StatusRequest;
import com.payflow.dto.request.UpdateTenantRequest;
import com.payflow.entity.*;
import com.payflow.entity.Tenant;
import com.payflow.exception.PayflowException;
import com.payflow.mapper.TenantMapper;
import com.payflow.repository.*;
import com.payflow.repository.TenantRepository;
import com.payflow.service.AuthService;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
public class TenantController implements org.springframework.boot.ApplicationRunner {

  private final AccountRepository accountStore;
  private final TenantRepository tenants;
  private final TenantMapper mapper;
  private final AuthService auth;

  @Value("${pf.bootstrap}")
  String initial;

  @Transactional
  public void run(org.springframework.boot.ApplicationArguments args) {
    if (tenants.count() == 0)
      onboard(new CreateTenantRequest("PLATFORM", "PayFlow", "UTC", initial), true);
  }

  private Object onboard(CreateTenantRequest b, boolean root) {
    Tenant t = new Tenant();
    t.tenantCode = b.tenantCode();
    t.tenantName = b.tenantName();
    t.timeZone = ZoneId.of(b.timeZone()).getId();
    t.status = "ACTIVE";
    t.createdAt = t.updatedAt = OffsetDateTime.now();
    t.createdBy = t.updatedBy = root ? "bootstrap" : "" + uid();
    tenants.saveAndFlush(t);
    auth.create(t.id, "admin", b.adminPassword(), root ? "SUPER_ADMIN" : "BANK_ADMIN", null);
    accountStore.save(
        Account.builder()
            .tenantId(t.id)
            .accountNo("TREASURY")
            .accountType("SYSTEM")
            .status("ACTIVE")
            .build());
    return mapper.summary(t);
  }

  @PostMapping
  @Transactional
  public Object add(@Valid @RequestBody CreateTenantRequest b) {
    need("TENANTS");
    return onboard(b, false);
  }

  @GetMapping
  Object list() {
    need("TENANTS");
    return tenants.findAll().stream().map(mapper::summary).toList();
  }

  private Tenant find(long id) {
    need("TENANTS");
    return tenants.findById(id).orElseThrow(() -> error(0));
  }

  @GetMapping("/{id}")
  Object get(@PathVariable long id) {
    return mapper.summary(find(id));
  }

  private Object save(Tenant t) {
    t.updatedBy = "" + uid();
    t.updatedAt = OffsetDateTime.now();
    return mapper.summary(tenants.saveAndFlush(t));
  }

  @PutMapping("/{id}")
  @Transactional
  public Object edit(@PathVariable long id, @Valid @RequestBody UpdateTenantRequest e) {
    var t = find(id);
    if (t.version != e.version()) throw new PayflowException(409, "PF1409", "Stale version");
    t.tenantName = e.tenantName();
    t.timeZone = ZoneId.of(e.timeZone()).getId();
    return save(t);
  }

  @PatchMapping("/{id}/status")
  @Transactional
  public Object state(@PathVariable long id, @Valid @RequestBody StatusRequest s) {
    check(id != bank());
    var t = find(id);
    t.status = s.status();
    return save(t);
  }
}
