package org.example.walletservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.walletservice.enums.OperationType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO для запроса на выполнение операции с кошельком.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletRequest {

    @NotNull(message = "walletId обязательный параметр")
    private UUID walletId;

    @NotNull(message = "operationType обязательный параметр")
    private OperationType operationType;

    @NotNull(message = "amount обязательный параметр")
    @Positive(message = "amount должен быть положительным")
    private BigDecimal amount;
}
