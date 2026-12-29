package com.payflow.controller;

import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.ChangePasswordRequest;
import com.payflow.dto.request.LoginRequest;
import com.payflow.dto.request.RefreshRequest;
import com.payflow.security.Actor;
import com.payflow.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
  private final AuthService service;

  @PostMapping("/login")
  Object login(@Valid @RequestBody LoginRequest l) {
    return service.login(l.tenantCode(), l.username(), l.password());
  }

  @PostMapping("/refresh")
  Object refresh(@Valid @RequestBody RefreshRequest r) {
    return service.rotate(r.refreshToken());
  }

  @PostMapping("/logout")
  Object logout() {
    service.revoke(uid());
    return true;
  }

  @PostMapping("/change-password")
  Object change(@Valid @RequestBody ChangePasswordRequest c) {
    service.change(c.oldPassword(), c.newPassword());
    return true;
  }

  @GetMapping("/me")
  Actor me() {
    return actor();
  }
}
