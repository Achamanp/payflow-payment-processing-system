package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_webhook_delivery")
@IdClass(BankKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookDelivery implements Persistable<BankKey> {
  @Id
  @Column(name = "TENANT_ID")
  public Long tenantId;

  @Id
  @GeneratedValue(strategy = GenerationType.TABLE, generator = "pfWebhookDelivery")
  @TableGenerator(
      name = "pfWebhookDelivery",
      table = "pf_id_generator",
      pkColumnName = "segment",
      valueColumnName = "next_val",
      pkColumnValue = "shared",
      initialValue = 10001,
      allocationSize = 1)
  @Column(name = "ID")
  public Long id;

  @Column(name = "EVENT_ID")
  public Long eventId;

  @Column(name = "HOOK_ID")
  public Long hookId;

  @Column(name = "STATUS")
  public String status;

  @Builder.Default
  @Column(name = "ATTEMPTS")
  public Long attempts = 0L;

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
