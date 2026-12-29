package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.CreateUserRequest;
import com.payflow.dto.request.StatusRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import com.payflow.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Set;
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
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
  private final BankUserRepository userStore;
  private final AuthService auth;

  @PostMapping
  @Transactional
  public Object add(@Valid @RequestBody CreateUserRequest u) {
    need("ADMIN");
    if ("SUPER_ADMIN".equals(u.role())) throw error(8);
    check(
        Set.of("BANK_ADMIN", "MERCHANT", "AUDITOR", "OPERATOR", "CHECKER", "INVESTIGATOR")
            .contains(u.role()));
    return Map.of("id", auth.create(bank(), u.username(), u.password(), u.role(), u.merchantId()));
  }

  @GetMapping
  Object users() {
    need("ADMIN");
    return records(userStore.users(bank()));
  }

  @PatchMapping("/{id}/status")
  @Transactional
  public Object status(@PathVariable long id, @Valid @RequestBody StatusRequest state) {
    need("ADMIN");
    check(id != uid());
    check(userStore.changeStatus(state.status(), bank(), id) == 1);
    auth.revoke(id);
    return true;
  }
}
