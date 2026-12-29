package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AccountStatusRequest(@NotBlank @Pattern(regexp = "ACTIVE|BLOCKED") String status) {}
