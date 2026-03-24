package org.example.walletservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.walletservice.config.BusinessProperties;
import org.example.walletservice.dto.WalletRequest;
import org.example.walletservice.dto.WalletResponse;
import org.example.walletservice.entity.Wallet;
import org.example.walletservice.enums.OperationType;
import org.example.walletservice.exception.business.InsufficientFundsException;
import org.example.walletservice.exception.business.InvalidOperationException;
import org.example.walletservice.exception.business.WalletNotFoundException;
import org.example.walletservice.repository.WalletRepository;
import org.example.walletservice.repository.WalletRepositoryCustom;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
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
    public void processTransaction(WalletRequest request) {
        UUID walletId = request.getWalletId();
        BigDecimal amount = request.getAmount();
        String operationType = request.getOperationType().name();

        log.debug("Обработка транзакции: кошелек={}, операция={}, сумма={}",
                walletId, operationType, amount);

        try {
            validateOperation(request.getOperationType(), amount);

            BigDecimal newBalance = walletRepositoryCustom.executeWalletTransaction(
                    walletId, amount, operationType);

            if (newBalance == null) {
                handleFailedTransaction(walletId, amount, operationType);
            } else {
                log.info("Транзакция успешно выполнена: кошелек={}, операция={}, сумма={}, новый баланс={}",
                        walletId, operationType, amount, newBalance);
            }

        } catch (DataAccessException e) {
            log.error("Ошибка базы данных при выполнении транзакции: кошелек={}", walletId, e);
            throw new RuntimeException("Ошибка базы данных при обработке транзакции", e);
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

    /**
     * Обработка неудачной транзакции.
     */
    private void handleFailedTransaction(UUID walletId, BigDecimal amount, String operationType) {
        if (OperationType.WITHDRAW.name().equals(operationType)) {
            BigDecimal currentBalance = walletRepository.findById(walletId)
                    .map(Wallet::getBalance)
                    .orElse(null);

            if (currentBalance == null) {
                log.warn("Кошелек не найден при снятии средств: {}", walletId);
                throw new WalletNotFoundException(walletId);
            } else {
                log.warn("Недостаточно средств: кошелек={}, баланс={}, запрошено={}",
                        walletId, currentBalance, amount);
                throw new InsufficientFundsException(walletId, currentBalance, amount);
            }
        } else {
            log.warn("Кошелек не найден при пополнении: {}", walletId);
            throw new WalletNotFoundException(walletId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "walletBalance", key = "#walletId")
    public WalletResponse getBalance(UUID walletId) {
        log.debug("Получение баланса кошелька: {}", walletId);

        try {
            WalletResponse response = walletRepository.findById(walletId)
                    .map(wallet -> WalletResponse.builder()
                            .walletId(wallet.getId())
                            .balance(wallet.getBalance())
                            .build())
                    .orElseThrow(() -> new WalletNotFoundException(walletId));

            log.debug("Баланс кошелька {}: {}", walletId, response.getBalance());
            return response;

        } catch (DataAccessException e) {
            log.error("Ошибка базы данных при получении баланса: кошелек={}", walletId, e);
            throw new RuntimeException("Ошибка базы данных при получении баланса", e);
        }
    }
}
