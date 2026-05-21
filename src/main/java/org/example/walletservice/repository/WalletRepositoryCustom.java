package org.example.walletservice.repository;

import org.example.walletservice.repository.result.TransactionResult;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Кастомные методы репозитория для работы с кошельками.
 * Реализует атомарные операции пополнения и снятия.
 */
public interface WalletRepositoryCustom {

    /**
     * Выполняет транзакцию по кошельку (пополнение или снятие).
     *
     * @param walletId идентификатор кошелька
     * @param amount сумма операции
     * @param operationType тип операции (DEPOSIT или WITHDRAW)
     * @return новый баланс кошелька или null, если операция не выполнена
     */
    TransactionResult executeWalletTransaction(UUID walletId, BigDecimal amount, String operationType);
}
