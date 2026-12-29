package com.payflow.security;

import static com.payflow.repository.DatabaseRepository.*;

public final class TenantContext {

  private static final ThreadLocal<Actor> current = new ThreadLocal<>();

  public static long sessionBank() {
    return current.get() == null ? -1 : bank();
  }

  public static void set(Actor actor) {
    current.set(actor);
  }

  public static void clear() {
    current.remove();
  }

  public static Actor actor() {
    if (current.get() == null) throw error(7);
    return current.get();
  }

  public static long bank() {
    return actor().bank();
  }

  public static long uid() {
    return actor().user();
  }

  public static void need(String permission) {
    if (!actor().permissions().contains(permission)) throw error(8);
  }
}
