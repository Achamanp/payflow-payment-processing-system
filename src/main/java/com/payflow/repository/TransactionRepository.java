package com.payflow.repository;

import com.payflow.entity.TransactionView;

public interface TransactionRepository
    extends org.springframework.data.jpa.repository.JpaRepository<TransactionView, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<TransactionView> {}
