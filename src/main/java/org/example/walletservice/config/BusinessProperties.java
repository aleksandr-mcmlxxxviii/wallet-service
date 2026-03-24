package org.example.walletservice.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Конфигурация бизнес-правил: лимиты операций, режим обслуживания.
 */
@Component
@RefreshScope
@ConfigurationProperties(prefix = "app.business")
@Data
@Slf4j
public class BusinessProperties {

    private BigDecimal minDeposit = BigDecimal.valueOf(10);
    private BigDecimal maxDeposit = BigDecimal.valueOf(100000);
    private BigDecimal minWithdraw = BigDecimal.valueOf(1);
    private BigDecimal maxWithdraw = BigDecimal.valueOf(10000);
    private boolean maintenanceMode = false;
    private Integer transactionTimeoutSeconds = 30;

    public void validateDeposit(BigDecimal amount) {
        checkMaintenanceMode();
        checkLimit(amount, minDeposit, maxDeposit, "пополнения");
    }

    public void validateWithdraw(BigDecimal amount) {
        checkMaintenanceMode();
        checkLimit(amount, minWithdraw, maxWithdraw, "снятия");
    }

    private void checkMaintenanceMode() {
        if (maintenanceMode) {
            log.warn("Сервис в режиме обслуживания");
            throw new IllegalStateException("Сервис временно недоступен");
        }
    }

    private void checkLimit(BigDecimal amount, BigDecimal min, BigDecimal max, String operationType) {
        if (amount.compareTo(min) < 0) {
            throw new IllegalArgumentException(
                    String.format("Минимальная сумма %s: %s, получено: %s", operationType, min, amount));
        }
        if (amount.compareTo(max) > 0) {
            throw new IllegalArgumentException(
                    String.format("Максимальная сумма %s: %s, получено: %s", operationType, max, amount));
        }
    }
}
