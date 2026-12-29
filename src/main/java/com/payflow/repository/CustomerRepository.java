package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface CustomerRepository extends JpaRepository<Customer, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.name as NAME from Customer x where"
          + " x.tenantId=?1")
  List<Tuple> customers(long tenantId);
}
