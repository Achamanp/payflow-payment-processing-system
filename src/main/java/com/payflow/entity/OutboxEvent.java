package com.payflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_outbox_event")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfOutboxEvent")
  @TableGenerator(
      name = "pfOutboxEvent",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "TOPIC")
  public String topic;

  @Column(name = "REF_ID")
  public Long refId;

  @Column(name = "STATE")
  public String state;

  @Builder.Default
  @Column(name = "ATTEMPTS")
  public Long attempts = 0L;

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
