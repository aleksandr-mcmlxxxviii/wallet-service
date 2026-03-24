package org.example.walletservice.repository;

import org.example.walletservice.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TestTransactionRepository extends JpaRepository<Transaction, UUID> {

    void deleteAll();
}