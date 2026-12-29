package com.payflow.aspect;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.entity.*;
import com.payflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.*;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

  private final AuditLogRepository auditLogStore;

  @Around(
      "within(@org.springframework.web.bind.annotation.RestController *) &&"
          + " @annotation(org.springframework.web.bind.annotation.PostMapping) ||"
          + " within(@org.springframework.web.bind.annotation.RestController *) &&"
          + " (@annotation(org.springframework.web.bind.annotation.PutMapping) ||"
          + " @annotation(org.springframework.web.bind.annotation.PatchMapping))")
  public Object around(ProceedingJoinPoint p) throws Throwable {
    long start = System.nanoTime();
    String op = p.getSignature().toShortString();
    try {
      Object result = p.proceed();
      if (org.springframework.security.core.context.SecurityContextHolder.getContext()
              .getAuthentication()
          instanceof
          org.springframework.security.authentication.UsernamePasswordAuthenticationToken)
        auditLogStore.save(
            AuditLog.builder()
                .tenantId(bank())
                .actor("" + uid())
                .activity(op)
                .traceId(MDC.get("trace"))
                .build());
      return result;
    } finally {
      LoggerFactory.getLogger(AuditAspect.class)
          .info(
              "{} trace={} durationMs={}",
              op,
              MDC.get("trace"),
              (System.nanoTime() - start) / 1000000);
    }
  }
}
