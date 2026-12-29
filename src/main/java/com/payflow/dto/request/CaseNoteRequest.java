package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CaseNoteRequest(@NotBlank String comments, String evidence) {}
