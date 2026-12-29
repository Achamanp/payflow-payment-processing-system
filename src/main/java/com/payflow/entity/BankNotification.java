package com.payflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "PF_NOTIFICATION")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankNotification implements Persistable<BankKey> {
  @Id
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pfBankNotification")
  @SequenceGenerator(name = "pfBankNotification", sequenceName = "PF_SEQ", allocationSize = 1)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "ID")
  public Long id;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NUMERIC)
  @Column(name = "EVENT_ID")
  public Long eventId;

  @Column(name = "CHANNEL")
  public String channel;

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
