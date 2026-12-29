package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "PF_RULE_EXECUTION")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleExecution implements Persistable<BankKey> {
  @Id
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pfRuleExecution")
  @SequenceGenerator(name = "pfRuleExecution", sequenceName = "PF_SEQ", allocationSize = 1)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "ID")
  public Long id;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "RULE_ID")
  public Long ruleId;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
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
