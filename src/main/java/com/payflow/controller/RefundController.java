package com.payflow.controller;

import com.payflow.dto.request.RefundRequest;
import com.payflow.service.PaymentService;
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
public class RefundController {
  private final PaymentService service;

  @PostMapping("/payments/{id}/refunds")
  Object refund(
      @RequestHeader("Idempotency-Key") String key,
      @PathVariable String id,
      @RequestBody RefundRequest r) {
    return service.refund(PaymentService.parse(id), key, r.amount()).response();
  }
}
