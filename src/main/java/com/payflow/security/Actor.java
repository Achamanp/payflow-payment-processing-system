package com.payflow.security;

import java.util.Set;

public record Actor(long bank, long user, String role, Long merchant, Set<String> permissions) {}
