package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateUserRequest(
    @NotBlank String username, @NotBlank String password, @NotBlank String role, Long merchantId) {}
