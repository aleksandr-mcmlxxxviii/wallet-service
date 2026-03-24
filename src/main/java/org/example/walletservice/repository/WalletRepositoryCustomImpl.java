package org.example.walletservice.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.extern.slf4j.Slf4j;
import org.example.walletservice.enums.OperationType;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Реализация кастомных методов репозитория.
 * Использует нативные SQL запросы для обеспечения атомарности операций.
 */
@Repository
@Slf4j
public class WalletRepositoryCustomImpl implements WalletRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public BigDecimal executeWalletTransaction(UUID walletId, BigDecimal amount, String operationType) {
        log.debug("Выполнение транзакции: кошелек={}, сумма={}, операция={}",
                walletId, amount, operationType);

        String sql = buildSql(operationType);

        try {
            Query query = entityManager.createNativeQuery(sql);
            query.setParameter("walletId", walletId);
            query.setParameter("amount", amount);
            query.setParameter("operationType", operationType);

            Object result = query.getSingleResult();
            BigDecimal newBalance = new BigDecimal(result.toString());
            log.debug("Транзакция успешна: кошелек={}, новый баланс={}", walletId, newBalance);
            return newBalance;

        } catch (NoResultException e) {
            log.debug("Транзакция не выполнена: кошелек={}, операция={}, сумма={} - кошелек не найден или недостаточно средств",
                    walletId, operationType, amount);
            return null;
        } catch (DataAccessException e) {
            log.error("Ошибка доступа к данным при выполнении транзакции: кошелек={}, операция={}",
                    walletId, operationType, e);
            throw new RuntimeException("Ошибка базы данных", e);
        } catch (Exception e) {
            log.error("Непредвиденная ошибка при выполнении транзакции: кошелек={}, операция={}",
                    walletId, operationType, e);
            throw new RuntimeException("Не удалось выполнить транзакцию", e);
        }
    }

    /**
     * Формирует SQL запрос в зависимости от типа операции.
     *
     * @param operationType тип операции (DEPOSIT или WITHDRAW)
     * @return SQL запрос для выполнения транзакции
     */
    private static String buildSql(String operationType) {
        boolean isWithdraw = OperationType.WITHDRAW.name().equals(operationType);
        String operator = isWithdraw ? "-" : "+";
        String balanceCondition = isWithdraw ? " AND balance >= :amount" : "";

        return String.format("""
                WITH updated_wallet AS (
                    UPDATE wallets
                    SET balance = balance %s :amount
                    WHERE id = :walletId%s
                    RETURNING balance
                )
                INSERT INTO transactions (id, wallet_id, operation_type, amount, created_at)
                SELECT gen_random_uuid(), :walletId, :operationType, :amount, CURRENT_TIMESTAMP
                FROM updated_wallet
                RETURNING (SELECT balance FROM updated_wallet)
                """, operator, balanceCondition);
    }
}
