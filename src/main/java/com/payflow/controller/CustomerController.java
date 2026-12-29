package com.payflow.controller;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.payflow.dto.request.CreateCustomerRequest;
import com.payflow.entity.*;
import com.payflow.repository.*;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

  private final CustomerRepository customerStore;

  @PostMapping
  Object create(@Valid @RequestBody CreateCustomerRequest o) {
    need("ADMIN");

    long id = customerStore.save(Customer.builder().tenantId(bank()).name(o.name()).build()).id;
    return Map.of("id", id);
  }

  @GetMapping
  Object list() {
    need("READ");
    return records(customerStore.customers(bank()));
  }
}
