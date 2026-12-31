package com.payflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "pf_tenant")
public class Tenant {
  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "bankSeq")
  @TableGenerator(
      name = "bankSeq",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "tenant",
      initialValue = 1,
      allocationSize = 1)
  public Long id;

  public String tenantCode, tenantName, status, timeZone, createdBy, updatedBy;
  public OffsetDateTime createdAt, updatedAt;

  @Version
  public long version;
}
