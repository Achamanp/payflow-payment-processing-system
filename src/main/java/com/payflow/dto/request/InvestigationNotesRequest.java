package com.payflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record InvestigationNotesRequest(@NotBlank String notes) {}
