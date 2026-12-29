package com.payflow.dto.response;

import java.time.Instant;

public record ApiResponse<T>(
    boolean success, String message, T data, Instant timestamp, String traceId) {}
