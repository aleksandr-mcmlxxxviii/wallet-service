package org.example.walletservice.controller;

import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.walletservice.dto.WalletRequest;
import org.example.walletservice.dto.WalletResponse;
import org.example.walletservice.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Контроллер для управления кошельками.
 * Обрабатывает запросы на пополнение, снятие средств и получение баланса.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Wallet API", description = "Управление кошельками: пополнение, снятие, проверка баланса")
public class WalletController {

    private final WalletService walletService;

    @PostMapping("/wallet")
    @Timed("wallet.transaction")
    @Operation(
            summary = "Выполнить операцию с кошельком",
            description = "Пополнение (DEPOSIT) или снятие (WITHDRAW) средств с кошелька"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Операция успешно выполнена"),
            @ApiResponse(responseCode = "400", description = "Неверный запрос"),
            @ApiResponse(responseCode = "404", description = "Кошелек не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<Void> processTransaction(@Valid @RequestBody WalletRequest request) {
        log.debug("Поступил запрос на выполнение транзакции: {}", request);
        walletService.processTransaction(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/wallets/{walletId}")
    @Timed("wallet.balance.get")
    @Operation(
            summary = "Получить баланс кошелька",
            description = "Возвращает текущий баланс кошелька по его идентификатору"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Баланс успешно получен"),
            @ApiResponse(responseCode = "400", description = "Неверный формат UUID"),
            @ApiResponse(responseCode = "404", description = "Кошелек не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<WalletResponse> getBalance(@PathVariable UUID walletId) {
        log.debug("Поступил запрос на получение баланса кошелька: {}", walletId);
        WalletResponse response = walletService.getBalance(walletId);
        return ResponseEntity.ok(response);
    }
}
