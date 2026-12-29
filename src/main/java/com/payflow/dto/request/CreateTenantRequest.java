package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTenantRequest(
    @NotBlank @Pattern(regexp = "[A-Z0-9_]{2,30}") String tenantCode,
    @NotBlank @Size(max = 150) String tenantName,
    @NotBlank String timeZone,
    @NotBlank String adminPassword) {}
