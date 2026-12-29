package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateTenantRequest(
    @NotBlank String tenantName, @NotBlank String timeZone, long version) {}
