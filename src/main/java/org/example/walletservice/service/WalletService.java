package org.example.walletservice.service;

import org.example.walletservice.dto.WalletRequest;
import org.example.walletservice.dto.WalletResponse;

import java.util.UUID;

/**
 * Сервис для работы с кошельками.
 */
public interface WalletService {

    WalletResponse processTransaction(WalletRequest request);

    WalletResponse getBalance(UUID walletId);
}
