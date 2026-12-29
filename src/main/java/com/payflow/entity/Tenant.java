package com.payflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "PF_TENANT")
public class Tenant {
  @Id
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bankSeq")
  @SequenceGenerator(name = "bankSeq", sequenceName = "PF_TENANT_SEQ", allocationSize = 1)
  public Long id;

  public String tenantCode, tenantName, status, timeZone, createdBy, updatedBy;
  public OffsetDateTime createdAt, updatedAt;

  @Version
  @Column(columnDefinition = "numeric(19,0)")
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  public long version;
}
