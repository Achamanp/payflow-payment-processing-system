package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@org.hibernate.annotations.Immutable
@Table(name = "pf_transaction")
public class TransactionView {
  @Id
  public Long id;

  @org.hibernate.annotations.TenantId
  public Long tenantId;

  public Long sourceId;

  public Long destId;

  public Long createdMs;

  public String status, kind, description;
  public BigDecimal amount, refunded;

  public String getTransactionId() {
    return "TXN" + id;
  }
}
