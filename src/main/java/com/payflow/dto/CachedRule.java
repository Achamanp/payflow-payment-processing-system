package com.payflow.dto;

import com.payflow.enums.RuleAction;
import com.payflow.enums.RuleField;
import com.payflow.enums.RuleOperator;
import java.math.BigDecimal;

public record CachedRule(
    long id, RuleField field, RuleOperator op, BigDecimal threshold, RuleAction action) {}
