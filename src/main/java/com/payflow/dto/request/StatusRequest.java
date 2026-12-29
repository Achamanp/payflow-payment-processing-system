package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record StatusRequest(
    @NotBlank @Pattern(regexp = "ACTIVE|INACTIVE|SUSPENDED") String status) {}
