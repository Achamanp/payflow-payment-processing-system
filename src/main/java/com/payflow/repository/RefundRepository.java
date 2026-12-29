package com.payflow.repository;

import com.payflow.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface RefundRepository extends JpaRepository<Refund, BankKey> {
  @Query("select count(*) from Refund x where x.tenantId=?1")
  long refundCount(long tenantId);
}
