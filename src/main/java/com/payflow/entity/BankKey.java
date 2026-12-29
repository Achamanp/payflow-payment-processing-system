package com.payflow.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BankKey implements java.io.Serializable {
  private Long tenantId;
  private Long id;
}
