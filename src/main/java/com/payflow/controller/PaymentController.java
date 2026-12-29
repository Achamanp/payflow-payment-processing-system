package com.payflow.controller;

import com.payflow.dto.request.FundAccountRequest;
import com.payflow.dto.request.PaymentRequest;
import com.payflow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PaymentController {
  private final PaymentService service;

  @PostMapping("/payments")
  Object transfer(
      @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody PaymentRequest r) {
    return service.transfer(key, r, false).response();
  }

  @PostMapping("/accounts/fund")
  Object fund(
      @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody FundAccountRequest f) {
    return service
        .transfer(
            key,
            new PaymentRequest(
                "TREASURY",
                f.destinationAccount(),
                f.amount(),
                "INR",
                "INTERNAL_TRANSFER",
                "Test funds"),
            true)
        .response();
  }

  @PostMapping("/payments/{id}/approve")
  Object approve(@PathVariable String id) {
    return service.approve(PaymentService.parse(id), true);
  }

  @PostMapping("/payments/{id}/reject")
  Object reject(@PathVariable String id) {
    return service.approve(PaymentService.parse(id), false);
  }
}
