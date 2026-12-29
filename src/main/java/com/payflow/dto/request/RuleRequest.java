package com.payflow.dto.request;

import com.payflow.enums.RuleAction;
import com.payflow.enums.RuleField;
import com.payflow.enums.RuleOperator;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RuleRequest(
    @NotBlank String ruleName,
    @NotNull RuleField field,
    @NotNull RuleOperator operator,
    @NotNull @Digits(integer = 17, fraction = 2) BigDecimal value,
    @NotNull RuleAction action,
    int priority,
    boolean active) {}
