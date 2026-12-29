package com.payflow.service;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import com.payflow.entity.*;
import com.payflow.exception.PayflowException;
import com.payflow.repository.*;
import com.payflow.security.Actor;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final RefreshTokenRepository refreshTokenStore;
  private final RolePermissionRepository rolePermissionStore;
  private final TenantRepository tenantStore;
  private final BankUserRepository userStore;
  private final UserRoleRepository userRoleStore;
  private final BCryptPasswordEncoder encoder;

  @Value("${pf.secret}")
  String secret;

  @jakarta.annotation.PostConstruct
  void validate() {
    if (secret.length() < 32)
      throw new IllegalArgumentException("JWT_SECRET requires 32+ characters");
  }

  public String password(String raw) {
    check(raw != null && raw.length() >= 12 && raw.getBytes(StandardCharsets.UTF_8).length <= 72);
    return encoder.encode(raw);
  }

  public long create(long tenant, String username, String raw, String role, Long merchant) {
    check("MERCHANT".equals(role) == (merchant != null));

    long id =
        userStore.save(
                BankUser.builder()
                    .tenantId(tenant)
                    .username(username)
                    .passwordHash(password(raw))
                    .status("ACTIVE")
                    .merchantId(merchant)
                    .build())
            .id;
    userRoleStore.save(UserRole.builder().tenantId(tenant).userId(id).roleName(role).build());
    return id;
  }

  private Map<String, Object> account(long t, long u) {
    var row = single(userStore.credentials(t, u));
    if (!"ACTIVE".equals(row.get("BANK_STATUS"))) throw error(6);
    if (!"ACTIVE".equals(row.get("STATUS")) || n(row, "LOCK_UNTIL") > System.currentTimeMillis())
      throw error(7);
    return row;
  }

  public Actor verify(String token) {
    try {
      var jwt = SignedJWT.parse(token);
      if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())
          || !jwt.verify(new MACVerifier(secret.getBytes(StandardCharsets.UTF_8)))) throw error(7);
      var c = jwt.getJWTClaimsSet();
      if (!c.getExpirationTime().after(new Date())) throw error(7);
      long t = c.getLongClaim("tenantId"), u = c.getLongClaim("userId");
      var row = account(t, u);
      if (n(row, "REV") != c.getLongClaim("rev")) throw error(7);
      String role = (String) row.get("ROLE_NAME");
      return new Actor(
          t,
          u,
          role,
          row.get("MERCHANT_ID") == null ? null : n(row, "MERCHANT_ID"),
          new HashSet<>(rolePermissionStore.permissions(role)));
    } catch (PayflowException e) {
      throw e;
    } catch (Exception e) {
      throw error(7);
    }
  }

  @Transactional(noRollbackFor = PayflowException.class)
  public Object login(String code, String name, String raw) {
    var banks = records(tenantStore.bankIds(code));
    if (banks.isEmpty()) throw error(7);
    long t = n(banks.getFirst(), "ID");
    var users = userStore.lockLogin(t, name);
    if (users.isEmpty()) throw error(7);
    long u = users.get().id;
    var row = account(t, u);
    if (raw.getBytes(StandardCharsets.UTF_8).length > 72
        || !encoder.matches(raw, (String) row.get("PASSWORD_HASH"))) {
      long failures = n(row, "FAILURES") + 1;
      userStore.failedLogin(
          failures >= 5 ? 0 : failures,
          failures >= 5 ? System.currentTimeMillis() + 900000 : 0,
          t,
          u);
      throw error(7);
    }
    userStore.resetAttempts(t, u);
    return issue(row);
  }

  private Object issue(Map<String, Object> row) {
    long t = n(row, "TENANT_ID"), u = n(row, "ID");
    var now = Instant.now();
    var jwt =
        new SignedJWT(
            new JWSHeader(JWSAlgorithm.HS256),
            new JWTClaimsSet.Builder()
                .subject("" + u)
                .claim("userId", u)
                .claim("tenantId", t)
                .claim("roles", List.of(row.get("ROLE_NAME")))
                .claim("rev", n(row, "REV"))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(900)))
                .jwtID(UUID.randomUUID().toString())
                .build());
    try {
      jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
    String refresh = t + "." + UUID.randomUUID() + UUID.randomUUID();
    refreshTokenStore.save(
        RefreshToken.builder()
            .tenantId(t)
            .userId(u)
            .digest(hash(refresh))
            .expiresAt(now.plusSeconds(604800).toEpochMilli())
            .build());
    return Map.of(
        "accessToken",
        jwt.serialize(),
        "refreshToken",
        refresh,
        "tokenType",
        "Bearer",
        "expiresIn",
        900);
  }

  @Transactional
  public Object rotate(String token) {
    String digest = hash(token);
    var rows = records(refreshTokenStore.validToken(digest, System.currentTimeMillis()));
    if (rows.isEmpty()) throw error(7);
    long t = n(rows.getFirst(), "TENANT_ID"), u = n(rows.getFirst(), "USER_ID");
    userStore.lockUser(t, u).orElseThrow(() -> missing());
    if (refreshTokenStore.consume(t, digest) != 1) throw error(7);
    return issue(account(t, u));
  }

  @Transactional
  public void revoke(long user) {
    userStore.revoke(bank(), user);
    refreshTokenStore.revokeAll(bank(), user);
  }

  @Transactional
  public void change(String old, String next) {
    var row = userStore.lockUser(bank(), uid()).orElseThrow(() -> missing());
    if (old.getBytes(StandardCharsets.UTF_8).length > 72 || !encoder.matches(old, row.passwordHash))
      throw error(7);
    userStore.changePassword(password(next), bank(), uid());
    revoke(uid());
  }
}
