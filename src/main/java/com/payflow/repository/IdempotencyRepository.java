package com.payflow.repository;

import com.payflow.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface IdempotencyRepository extends JpaRepository<Idempotency, BankKey> {
  Optional<Idempotency> findByTenantIdAndRequestKey(long tenantId, String requestKey);
}
