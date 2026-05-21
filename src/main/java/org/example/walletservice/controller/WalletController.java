package org.example.walletservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @Operation(summary = "Выполнить транзакцию",
            description = "Пополнение или снятие средств с кошелька")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Транзакция успешно выполнена",
                    content = @Content(schema = @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "400", description = "Неверный запрос (недостаточно средств, неверная сумма и т.д.)"),
            @ApiResponse(responseCode = "404", description = "Кошелек не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<WalletResponse> processTransaction(@Valid @RequestBody WalletRequest request) {
        log.info("Получен запрос на транзакцию: кошелек={}, операция={}, сумма={}",
                request.getWalletId(), request.getOperationType(), request.getAmount());
        WalletResponse response = walletService.processTransaction(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/wallets/{walletId}")
    @Operation(summary = "Получить баланс кошелька",
            description = "Возвращает текущий баланс кошелька по его ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Баланс успешно получен",
                    content = @Content(schema = @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "400", description = "Неверный формат walletId"),
            @ApiResponse(responseCode = "404", description = "Кошелек не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<WalletResponse> getBalance(@PathVariable UUID walletId) {
        log.info("Получен запрос на получение баланса: кошелек={}", walletId);
        WalletResponse response = walletService.getBalance(walletId);
        return ResponseEntity.ok(response);
    }
}
