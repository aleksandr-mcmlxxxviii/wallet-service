package org.example.walletservice.exception.business;

import lombok.Getter;

import java.util.UUID;

/**
 * Исключение, выбрасываемое когда кошелек не найден.
 */
@Getter
public class WalletNotFoundException extends RuntimeException {

    private final UUID walletId;

    public WalletNotFoundException(UUID walletId) {
        super(String.format("Кошелек не найден с id: %s", walletId));
        this.walletId = walletId;
    }
}
