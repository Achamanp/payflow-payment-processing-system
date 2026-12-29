package com.payflow.security;

import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BankResolver
    implements org.hibernate.context.spi.CurrentTenantIdentifierResolver<Long>,
        org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer {
  public Long resolveCurrentTenantIdentifier() {
    return TenantContext.sessionBank();
  }

  public boolean validateExistingCurrentSessions() {
    return true;
  }

  public void customize(Map<String, Object> props) {
    props.put(org.hibernate.cfg.AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
  }
}
