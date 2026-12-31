package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_transaction")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransaction implements Persistable<BankKey> {
  @Id
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfPaymentTransaction")
  @TableGenerator(
      name = "pfPaymentTransaction",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  public Long id;

  public Long sourceId;

  public Long destId;

  public Long maker;

  public Long checkerId;

  public String kind;

  @Column(precision = 19, scale = 2)
  public BigDecimal amount;

  @Builder.Default
  @Column(precision = 19, scale = 2)
  public BigDecimal refunded = BigDecimal.ZERO;

  public String status;
  public String description;

  public Long createdMs;

  public Long postedMs;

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
