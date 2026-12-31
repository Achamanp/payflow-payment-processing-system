package com.payflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_settlement")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Settlement implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfSettlement")
  @TableGenerator(
      name = "pfSettlement",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "MERCHANT_ID")
  public Long merchantId;

  @Column(name = "BUSINESS_DAY")
  public String businessDay;

  @Column(name = "GROSS", precision = 19, scale = 2)
  public BigDecimal gross;

  @Column(name = "REFUNDS", precision = 19, scale = 2)
  public BigDecimal refunds;

  @Column(name = "FEE", precision = 19, scale = 2)
  public BigDecimal fee;

  @Column(name = "NET", precision = 19, scale = 2)
  public BigDecimal net;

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
