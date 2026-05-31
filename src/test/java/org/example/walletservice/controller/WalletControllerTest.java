package org.example.walletservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.walletservice.TestcontainersConfiguration;
import org.example.walletservice.dto.WalletRequest;
import org.example.walletservice.entity.Wallet;
import org.example.walletservice.enums.OperationType;
import org.example.walletservice.repository.TestTransactionRepository;
import org.example.walletservice.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("Тесты кошелька")
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TestTransactionRepository transactionRepository;

    private UUID testWalletId;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        walletRepository.deleteAll();

        Wallet wallet = new Wallet();
        wallet.setBalance(BigDecimal.valueOf(1000));
        Wallet savedWallet = walletRepository.save(wallet);
        testWalletId = savedWallet.getId();
    }

    /**
     * Утилитарный метод для формирования JSON-запроса к эндпоинту /api/v1/wallet
     *
     * @param walletId      UUID кошелька
     * @param operationType тип операции (DEPOSIT или WITHDRAW)
     * @param amount        сумма операции
     * @return JSON-строка для отправки в теле запроса
     */
    private static String transactionRequest(UUID walletId, OperationType operationType, int amount) {
        return String.format("""
                {
                    "walletId": "%s",
                    "operationType": "%s",
                    "amount": %d
                }
                """, walletId, operationType, amount);
    }

    private WalletRequest createRequest(UUID walletId, OperationType operationType, BigDecimal amount) {
        WalletRequest request = new WalletRequest();
        request.setWalletId(walletId);
        request.setOperationType(operationType);
        request.setAmount(amount);
        return request;
    }

    @Test
    @DisplayName("GET /api/v1/wallets/{id} - получение баланса существующего кошелька")
    void getBalance_ShouldReturnCorrectBalance() throws Exception {
        mockMvc.perform(get("/api/v1/wallets/{id}", testWalletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(1000.00));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - пополнение кошелька (DEPOSIT)")
    void deposit_ShouldIncreaseBalance() throws Exception {
        String requestBody = transactionRequest(testWalletId, OperationType.DEPOSIT, 500);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(1500.00));

        Wallet updatedWallet = walletRepository.findById(testWalletId).orElseThrow();
        assertThat(updatedWallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1500));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - снятие средств (WITHDRAW)")
    void withdraw_ShouldDecreaseBalance() throws Exception {
        String requestBody = transactionRequest(testWalletId, OperationType.WITHDRAW, 300);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(700));

        Wallet updatedWallet = walletRepository.findById(testWalletId).orElseThrow();
        assertThat(updatedWallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(700));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка при недостатке средств (400)")
    void withdraw_InsufficientFunds_ShouldReturn400() throws Exception {
        String requestBody = transactionRequest(testWalletId, OperationType.WITHDRAW, 2000);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Недостаточно средств")));
    }

    @Test
    @DisplayName("GET /api/v1/wallets/{id} - кошелек не найден (404)")
    void getBalance_NonExistentWallet_ShouldReturn404() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/wallets/{id}", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("Кошелек не найден")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - пополнение несуществующего кошелька (404)")
    void deposit_WalletNotFound_ShouldReturn404() throws Exception {
        UUID nonExistentId = UUID.randomUUID();
        String requestBody = transactionRequest(nonExistentId, OperationType.DEPOSIT, 100);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("Кошелек не найден")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - снятие с несуществующего кошелька (404)")
    void withdraw_WalletNotFound_ShouldReturn404() throws Exception {
        UUID nonExistentId = UUID.randomUUID();
        String requestBody = transactionRequest(nonExistentId, OperationType.WITHDRAW, 100);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("Кошелек не найден")));
    }

    @Test
    @DisplayName("GET /api/v1/wallets/{id} - неверный формат UUID (400)")
    void getBalance_InvalidUUID_ShouldReturn400() throws Exception {
        mockMvc.perform(get("/api/v1/wallets/{id}", "invalid-uuid-format"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Неверный формат UUID")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - невалидный JSON (400)")
    void processTransaction_InvalidJson_ShouldReturn400() throws Exception {
        String invalidJson = String.format("""
        {
            "walletId": "%s",
            "operationType":,
            "amount"
        }
        """, testWalletId);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Неверный формат JSON")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - отрицательная сумма (400)")
    void processTransaction_NegativeAmount_ShouldReturn400() throws Exception {
        WalletRequest request = createRequest(testWalletId, OperationType.DEPOSIT, BigDecimal.valueOf(-100));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("amount должен быть положительным")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - нулевая сумма (400)")
    void processTransaction_ZeroAmount_ShouldReturn400() throws Exception {
        WalletRequest request = createRequest(testWalletId, OperationType.DEPOSIT, BigDecimal.ZERO);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("amount должен быть положительным")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - неверный тип операции (400)")
    void processTransaction_InvalidOperationType_ShouldReturn400() throws Exception {
        String invalidJson = String.format("""
        {
            "walletId": "%s",
            "operationType": "INVALID",
            "amount": 100
        }
        """, testWalletId);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Неверный тип операции")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - отсутствует walletId (400)")
    void processTransaction_MissingWalletId_ShouldReturn400() throws Exception {
        String invalidJson = """
        {
            "operationType": "DEPOSIT",
            "amount": 100
        }
        """;

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("walletId обязательный параметр")));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - отсутствует amount (400)")
    void processTransaction_MissingAmount_ShouldReturn400() throws Exception {
        String invalidJson = String.format("""
        {
            "walletId": "%s",
            "operationType": "DEPOSIT"
        }
        """, testWalletId);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("amount обязательный параметр")));
    }
}
