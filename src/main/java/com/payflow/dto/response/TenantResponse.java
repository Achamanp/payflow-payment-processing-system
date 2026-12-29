package com.payflow.dto.response;

public record TenantResponse(
    Long id, String tenantCode, String tenantName, String timeZone, String status, long version) {}
