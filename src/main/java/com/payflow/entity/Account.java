package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "PF_ACCOUNT")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Account implements Persistable<BankKey> {
  @Id
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pfAccount")
  @SequenceGenerator(name = "pfAccount", sequenceName = "PF_SEQ", allocationSize = 1)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "ID")
  public Long id;

  @Column(name = "ACCOUNT_NO")
  public String accountNo;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "CUSTOMER_ID")
  public Long customerId;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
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

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Version
  @Builder.Default
  @Column(name = "VERSION", columnDefinition = "numeric(19,0)")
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
