package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record FundAccountRequest(
    @NotBlank @Pattern(regexp = "[0-9]{1,30}") String destinationAccount, BigDecimal amount) {}
