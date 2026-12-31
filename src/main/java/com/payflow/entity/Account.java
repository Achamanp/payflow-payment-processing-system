package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_account")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Account implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfAccount")
  @TableGenerator(
      name = "pfAccount",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "ACCOUNT_NO")
  public String accountNo;

  @Column(name = "CUSTOMER_ID")
  public Long customerId;

  @Column(name = "MERCHANT_ID")
  public Long merchantId;

  @Column(name = "ACCOUNT_TYPE")
  public String accountType;

  @Builder.Default
  @Column(name = "BALANCE", precision = 19, scale = 2)
  public BigDecimal balance = BigDecimal.ZERO;

  @Builder.Default
  @Column(name = "CURRENCY")
  public String currency = "INR";

  @Column(name = "STATUS")
  public String status;

  @Version
  @Builder.Default
  @Column(name = "VERSION")
  public Long version = 0L;

  @Builder.Default
  @Column(name = "CREATED_AT")
  public OffsetDateTime createdAt = OffsetDateTime.now();

  @Builder.Default
  @Column(name = "UPDATED_AT")
  public OffsetDateTime updatedAt = OffsetDateTime.now();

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

  @PrePersist
  void assignNumber() {
    if (accountNo == null) accountNo = String.format(Locale.ROOT, "%08d", id);
  }
}
