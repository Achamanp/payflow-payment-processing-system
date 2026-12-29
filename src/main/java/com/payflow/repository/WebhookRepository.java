package com.payflow.repository;

import com.payflow.entity.*;
import jakarta.persistence.Tuple;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface WebhookRepository extends JpaRepository<Webhook, BankKey> {
  @Query("select x.id as ID from Webhook x where x.tenantId=?1")
  List<Tuple> registeredHooks(long tenantId);
}
