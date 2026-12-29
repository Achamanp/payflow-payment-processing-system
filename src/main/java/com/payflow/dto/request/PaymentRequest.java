package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PaymentRequest(
    @NotBlank @Pattern(regexp = "[0-9]{1,30}") String sourceAccount,
    @NotBlank @Pattern(regexp = "[0-9]{1,30}") String destinationAccount,
    BigDecimal amount,
    @NotBlank String currency,
    @NotBlank String paymentMode,
    @Size(max = 250) String description) {}
