package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.AccountStatusRequest;
import com.payflow.dto.request.OpenAccountRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

  private final AccountRepository accountStore;

  @PostMapping
  Object open(@RequestBody OpenAccountRequest o) {
    need("ADMIN");
    check((o.customerId() == null) != (o.merchantId() == null));

    Account created =
        accountStore.save(
            Account.builder()
                .tenantId(bank())
                .customerId(o.customerId())
                .merchantId(o.merchantId())
                .accountType(o.customerId() == null ? "MERCHANT" : "CUSTOMER")
                .status("ACTIVE")
                .build());
    return Map.of("id", created.id, "accountNumber", created.accountNo);
  }

  @GetMapping
  Object balances() {
    need("READ");
    return records(accountStore.balances(bank()));
  }

  @PatchMapping("/{no}/status")
  Object block(@PathVariable String no, @Valid @RequestBody AccountStatusRequest s) {
    need("ADMIN");
    check(accountStore.changeStatus(s.status(), java.time.OffsetDateTime.now(), bank(), no) == 1);
    return true;
  }
}
