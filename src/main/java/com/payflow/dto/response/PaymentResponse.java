package com.payflow.dto.response;

import static com.payflow.repository.DatabaseRepository.*;

import java.math.BigDecimal;

public record PaymentResponse(
    String transactionId, String status, BigDecimal amount, String currency, String message) {
  public PaymentResponse response() {
    switch (status) {
      case "REJECTED":
        throw error(10);
      case "FAILED":
        throw error(1);
      default:
        return this;
    }
  }
}
