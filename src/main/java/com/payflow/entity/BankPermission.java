package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "pf_permission")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankPermission implements Persistable<String> {
  @Id
  @Column(name = "ACTION_NAME")
  public String actionName;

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
  public String getId() {
    return actionName;
  }
}
