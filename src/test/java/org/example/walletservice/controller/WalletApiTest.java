package org.example.walletservice.controller;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.parsing.Parser;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("API тесты кошелька (RestAssured)")
class WalletApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    UUID TEST_WALLET_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    UUID FAKE_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        RestAssured.defaultParser = Parser.JSON;

        jdbcTemplate.execute("DELETE FROM transactions");
        jdbcTemplate.execute("DELETE FROM wallets");

        jdbcTemplate.update(
                "INSERT INTO wallets (id, balance) VALUES (?, ?)",
                TEST_WALLET_ID, 1000
        );
    }

    /**
     * Утилитарный метод для формирования JSON-запроса к эндпоинту /api/v1/wallet
     *
     * @param walletId      UUID кошелька
     * @param operationType тип операции (DEPOSIT или WITHDRAW)
     * @param amount        сумма операции
     * @return JSON-строка для отправки в теле запроса
     */
    private static String transactionRequest(UUID walletId, String operationType, int amount) {
        return String.format("""
                {
                    "walletId": "%s",
                    "operationType": "%s",
                    "amount": %d
                }
                """, walletId, operationType, amount);
    }

    /**
     * Проверяет баланс кошелька в базе данных
     *
     * @param walletId UUID кошелька
     * @param expectedBalance ожидаемый баланс
     */
    private void assertBalanceInDatabase(UUID walletId, int expectedBalance) {
        Integer balance = jdbcTemplate.queryForObject(
                "SELECT balance FROM wallets WHERE id = ?",
                Integer.class,
                walletId
        );
        assertNotNull(balance, "Баланс пуст для walletId: " + walletId);
        assertEquals(expectedBalance, balance);
    }

    @Test
    @Order(1)
    @DisplayName("POST /api/v1/wallet - успешное пополнение (DEPOSIT)")
    void deposit_ShouldIncreaseBalance() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "DEPOSIT", 500);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("walletId", equalTo(TEST_WALLET_ID.toString()))
                .body("balance", is(1500.0f));

        assertBalanceInDatabase(TEST_WALLET_ID, 1500);
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/v1/wallet - успешное снятие (WITHDRAW)")
    void withdraw_ShouldDecreaseBalance() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "WITHDRAW", 300);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("walletId", equalTo(TEST_WALLET_ID.toString()))
                .body("balance", is(700f));

        assertBalanceInDatabase(TEST_WALLET_ID, 700);
    }

    @Test
    @Order(3)
    @DisplayName("GET /api/v1/wallets/{walletId} - получение баланса")
    void getBalance_ShouldReturnCurrentBalance() {
        given()
                .when()
                .get("/api/v1/wallets/{walletId}", TEST_WALLET_ID)
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("walletId", equalTo(TEST_WALLET_ID.toString()))
                .body("balance", is(1000f));

        assertBalanceInDatabase(TEST_WALLET_ID, 1000);
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка при недостатке средств (400)")
    void withdraw_InsufficientFunds_ShouldReturnError() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "WITHDRAW", 10000);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("Недостаточно средств"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: кошелёк не найден (404)")
    void withdraw_WalletNotFound_ShouldReturn404() {
        String requestBody = transactionRequest(FAKE_ID, "WITHDRAW", 100);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(404)
                .body("message", containsString("Кошелек не найден"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - пополнение несуществующего кошелька (404)")
    void deposit_WalletNotFound_ShouldReturn404() {
        String requestBody = transactionRequest(FAKE_ID, "DEPOSIT", 100);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(404)
                .body("message", containsString("Кошелек не найден"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: неверный тип операции (400)")
    void deposit_InvalidOperationType_ShouldReturn400() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "INVALID", 100);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("Неверный тип операции"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: отрицательная сумма (400)")
    void deposit_NegativeAmount_ShouldReturn400() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "DEPOSIT", -100);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("amount должен быть положительным"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: нулевая сумма (400)")
    void deposit_ZeroAmount_ShouldReturn400() {
        String requestBody = transactionRequest(TEST_WALLET_ID, "DEPOSIT", 0);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("amount должен быть положительным"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: отсутствует поле amount (400)")
    void deposit_MissingAmount_ShouldReturn400() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "DEPOSIT"
                }
                """, TEST_WALLET_ID);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("amount обязательный параметр"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: отсутствует поле walletId (400)")
    void deposit_MissingWalletId_ShouldReturn400() {
        String requestBody = """
                {
                    "operationType": "DEPOSIT",
                    "amount": 100
                }
                """;

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("walletId обязательный параметр"));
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
                """, TEST_WALLET_ID);

        given()
                .contentType(ContentType.JSON)
                .body(invalidJson)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("Неверный формат JSON"));
    }

    @Test
    @DisplayName("GET /api/v1/wallets/{walletId} - неверный формат UUID (400)")
    void getBalance_InvalidUUID_ShouldReturn400() {
        given()
                .when()
                .get("/api/v1/wallets/{walletId}", "invalid-uuid")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("message", containsString("Неверный формат UUID"));
    }
}
