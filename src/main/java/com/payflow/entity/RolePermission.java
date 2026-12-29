package com.payflow.entity;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "PF_ROLE_PERMISSION")
@IdClass(PermissionKey.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RolePermission implements Persistable<PermissionKey> {
  @Id
  @Column(name = "ROLE_NAME")
  public String roleName;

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
  public PermissionKey getId() {
    return new PermissionKey(roleName, actionName);
  }
}
