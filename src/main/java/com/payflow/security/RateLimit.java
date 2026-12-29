package com.payflow.security;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.exception.PayflowException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RateLimit {
  private final StringRedisTemplate redis;

  @Value("${pf.integrations}")
  boolean enabled;

  public void apply(String key, int max) {
    if (!enabled) return;
    String window = "rate:" + hash(key) + ":" + System.currentTimeMillis() / 60000;
    Long count = redis.opsForValue().increment(window);
    if (count != null && count == 1) redis.expire(window, Duration.ofMinutes(2));
    if (count != null && count > max)
      throw new PayflowException(429, "PF1429", "Rate limit exceeded");
  }
}
