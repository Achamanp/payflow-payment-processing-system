package com.payflow.dto;

import java.math.BigDecimal;

public record BankEntry(BigDecimal amount, String status) {}
