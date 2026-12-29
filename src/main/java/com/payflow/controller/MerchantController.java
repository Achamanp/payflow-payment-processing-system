package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.CreateMerchantRequest;
import com.payflow.dto.request.StatusRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/merchants")
@RequiredArgsConstructor
public class MerchantController {
  private final DatabaseRepository db;
  private final MerchantRepository merchantStore;

  @PostMapping
  Object create(@Valid @RequestBody CreateMerchantRequest o) {
    need("ADMIN");

    long id =
        merchantStore.save(
                Merchant.builder().tenantId(bank()).name(o.name()).status("ACTIVE").build())
            .id;
    return Map.of("id", id);
  }

  @GetMapping
  Object list() {
    need("READ");
    return records(merchantStore.merchants(bank()));
  }

  @PatchMapping("/{id}/status")
  @Transactional
  public Object block(@PathVariable long id, @Valid @RequestBody StatusRequest s) {
    need("ADMIN");
    db.lockBank();
    check(merchantStore.changeStatus(s.status(), bank(), id) == 1);
    return true;
  }
}
