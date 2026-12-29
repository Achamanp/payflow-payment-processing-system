package com.payflow.exception;

public class PayflowException extends RuntimeException {
  public final int status;
  public final String code;

  public PayflowException(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}
