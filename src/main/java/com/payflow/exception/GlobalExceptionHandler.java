package com.payflow.exception;

import static com.payflow.repository.DatabaseRepository.*;

import com.payflow.dto.response.ApiResponse;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.*;
import org.springframework.http.converter.*;
import org.springframework.http.server.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice(basePackages = "com.payflow")
public class GlobalExceptionHandler implements ResponseBodyAdvice<Object> {

  public static Map<String, Object> failure(PayflowException e) {
    return Map.of(
        "success",
        false,
        "errorCode",
        e.code,
        "message",
        e.getMessage(),
        "timestamp",
        Instant.now().toString(),
        "traceId",
        Objects.toString(MDC.get("trace"), "unknown"));
  }

  @ExceptionHandler(PayflowException.class)
  ResponseEntity<?> fail(PayflowException e) {
    return ResponseEntity.status(e.status).body(failure(e));
  }

  @ExceptionHandler({
    org.springframework.dao.DataIntegrityViolationException.class,
    org.springframework.dao.ConcurrencyFailureException.class
  })
  ResponseEntity<?> conflict() {
    return fail(new PayflowException(409, "PF1409", "Conflict with existing data"));
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    DateTimeException.class,
    org.springframework.web.bind.MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    org.springframework.web.bind.ServletRequestBindingException.class,
    org.springframework.beans.TypeMismatchException.class
  })
  ResponseEntity<?> bad() {
    return fail(error(0));
  }

  public boolean supports(MethodParameter p, Class<? extends HttpMessageConverter<?>> c) {
    return p.getContainingClass() != GlobalExceptionHandler.class;
  }

  public Object beforeBodyWrite(
      Object b,
      MethodParameter p,
      MediaType m,
      Class<? extends HttpMessageConverter<?>> c,
      ServerHttpRequest q,
      ServerHttpResponse r) {
    return new ApiResponse<>(true, "OK", b, Instant.now(), MDC.get("trace"));
  }
}
