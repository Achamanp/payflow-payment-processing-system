package com.payflow.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PermissionKey implements java.io.Serializable {
  private String roleName;
  private String actionName;
}
