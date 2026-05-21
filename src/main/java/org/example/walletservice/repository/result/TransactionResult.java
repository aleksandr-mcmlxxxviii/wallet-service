package org.example.walletservice.repository.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public class TransactionResult {
    private final TransactionStatus status;
    private final BigDecimal newBalance;
    private final String errorMessage;

    public static TransactionResult success(BigDecimal newBalance) {
        return new TransactionResult(TransactionStatus.SUCCESS, newBalance, null);
    }

    public static TransactionResult walletNotFound() {
        return new TransactionResult(TransactionStatus.WALLET_NOT_FOUND, null, "Кошелек не найден");
    }

    public static TransactionResult insufficientFunds(BigDecimal currentBalance, BigDecimal requested) {
        return new TransactionResult(TransactionStatus.INSUFFICIENT_FUNDS, null,
                String.format("Недостаточно средств: баланс=%s, запрошено=%s", currentBalance, requested));
    }
}
