package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface SettlementRepository extends JpaRepository<Settlement, BankKey> {
  @Query(
      "select x.tenantId as TENANT_ID, x.id as ID, x.merchantId as MERCHANT_ID, x.businessDay as"
          + " BUSINESS_DAY, x.gross as GROSS, x.refunds as REFUNDS, x.fee as FEE, x.net as NET from"
          + " Settlement x where x.tenantId=?1 order by x.id desc")
  List<Tuple> settlements(long tenantId);

  @Query("select x.net from Settlement x where x.tenantId=?1")
  BigDecimal netAmount(long tenantId);
}
