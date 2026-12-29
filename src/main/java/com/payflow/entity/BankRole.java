package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "PF_ROLE")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankRole implements Persistable<String> {
  @Id
  @Column(name = "ROLE_NAME")
  public String roleName;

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
    return roleName;
  }
}
