package org.example.walletservice.exception.business;

import lombok.Getter;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Исключение, выбрасываемое когда недостаточно средств для снятия.
 */
@Getter
public class InsufficientFundsException extends RuntimeException {

    private final UUID walletId;
    private final BigDecimal balance;
    private final BigDecimal requestedAmount;

    public InsufficientFundsException(UUID walletId, BigDecimal balance, BigDecimal requestedAmount) {
        super(String.format("Недостаточно средств в кошельке %s. Баланс: %s, Запрошено: %s",
                walletId, balance, requestedAmount));
        this.walletId = walletId;
        this.balance = balance;
        this.requestedAmount = requestedAmount;
    }
}
