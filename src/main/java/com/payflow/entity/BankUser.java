package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_user")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankUser implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfBankUser")
  @TableGenerator(
      name = "pfBankUser",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "USERNAME")
  public String username;

  @Column(name = "PASSWORD_HASH")
  public String passwordHash;

  @Column(name = "STATUS")
  public String status;

  @Builder.Default
  @Column(name = "FAILURES")
  public Long failures = 0L;

  @Builder.Default
  @Column(name = "LOCK_UNTIL")
  public Long lockUntil = 0L;

  @Builder.Default
  @Column(name = "REV")
  public Long rev = 0L;

  @Column(name = "MERCHANT_ID")
  public Long merchantId;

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
