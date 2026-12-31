package com.payflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_recon_file")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconFile implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfReconFile")
  @TableGenerator(
      name = "pfReconFile",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "DIGEST")
  public String digest;

  @Column(name = "BUSINESS_DAY")
  public String businessDay;

  @Lob
  @Column(name = "CONTENT")
  public String content;

  @Column(name = "STATE")
  public String state;

  @Builder.Default
  @Column(name = "CREATED_AT")
  public OffsetDateTime createdAt = OffsetDateTime.now();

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
