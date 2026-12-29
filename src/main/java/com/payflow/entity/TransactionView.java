package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@org.hibernate.annotations.Immutable
@Table(name = "PF_TRANSACTION")
public class TransactionView {
  @Id
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public Long id;

  @org.hibernate.annotations.TenantId
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public Long tenantId;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public Long sourceId;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public Long destId;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public Long createdMs;

  public String status, kind, description;
  public BigDecimal amount, refunded;

  public String getTransactionId() {
    return "TXN" + id;
  }
}
