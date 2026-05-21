package org.example.walletservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.walletservice.config.BusinessProperties;
import org.example.walletservice.dto.WalletRequest;
import org.example.walletservice.dto.WalletResponse;
import org.example.walletservice.enums.OperationType;
import org.example.walletservice.exception.business.InsufficientFundsException;
import org.example.walletservice.exception.business.InvalidOperationException;
import org.example.walletservice.exception.business.WalletNotFoundException;
import org.example.walletservice.repository.WalletRepository;
import org.example.walletservice.repository.WalletRepositoryCustom;
import org.example.walletservice.repository.result.TransactionResult;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Реализация сервиса для работы с кошельками.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final WalletRepositoryCustom walletRepositoryCustom;
    private final BusinessProperties businessProperties;

    @Override
    @Transactional
    @CacheEvict(value = "walletBalance", key = "#request.walletId")
    public WalletResponse processTransaction(WalletRequest request) {
        UUID walletId = request.getWalletId();
        BigDecimal amount = request.getAmount();
        OperationType operationType = request.getOperationType();

        log.debug("Обработка транзакции: кошелек={}, операция={}, сумма={}",
                walletId, operationType, amount);

        validateOperation(operationType, amount);

        TransactionResult result = walletRepositoryCustom.executeWalletTransaction(
                walletId,
                amount,
                operationType.name()
        );

        switch (result.getStatus()) {
            case SUCCESS:
                log.info("Транзакция успешно выполнена: кошелек={}, операция={}, сумма={}, новый баланс={}",
                        walletId, operationType, amount, result.getNewBalance());
                return new WalletResponse(walletId, result.getNewBalance());

            case WALLET_NOT_FOUND:
                log.warn("Кошелек не найден: {}", walletId);
                throw new WalletNotFoundException(walletId);

            case INSUFFICIENT_FUNDS:
                log.warn("Недостаточно средств: кошелек={}, запрошено={}", walletId, amount);
                throw new InsufficientFundsException(walletId, amount);

            default:
                log.error("Неизвестный статус транзакции: {} для кошелька={}", result.getStatus(), walletId);
                throw new IllegalStateException("Неожиданный статус транзакции: " + result.getStatus());
        }
    }

    /**
     * Проверка бизнес-правил для операции.
     */
    private void validateOperation(OperationType operationType, BigDecimal amount) {
        switch (operationType) {
            case DEPOSIT:
                businessProperties.validateDeposit(amount);
                break;
            case WITHDRAW:
                businessProperties.validateWithdraw(amount);
                break;
            default:
                throw new InvalidOperationException(operationType.name(),
                        "Неподдерживаемый тип операции: " + operationType);
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "walletBalance", key = "#walletId")
    public WalletResponse getBalance(UUID walletId) {
        log.debug("Получение баланса кошелька: {}", walletId);

        return walletRepository.findById(walletId)
                .map(wallet -> WalletResponse.builder()
                        .walletId(wallet.getId())
                        .balance(wallet.getBalance())
                        .build())
                .orElseThrow(() -> {
                    log.warn("Кошелек не найден: {}", walletId);
                    return new WalletNotFoundException(walletId);
                });
    }
}
