package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_rule_execution")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleExecution implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfRuleExecution")
  @TableGenerator(
      name = "pfRuleExecution",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "RULE_ID")
  public Long ruleId;

  @Column(name = "TX_ID")
  public Long txId;

  @Column(name = "RESULT")
  public String result;

  @Transient @Builder.Default private boolean fresh = true;

  @PostLoad
  @PostPersist
  private void loaded() {
    fresh = false;
  }

  @Override
  @com.fasterxml.jackson.annotation.JsonIgnore
  public boolean isNew() {
    return fresh;
  }

  @Override
  @com.fasterxml.jackson.annotation.JsonIgnore
  public BankKey getId() {
    return new BankKey(tenantId, id);
  }
}
