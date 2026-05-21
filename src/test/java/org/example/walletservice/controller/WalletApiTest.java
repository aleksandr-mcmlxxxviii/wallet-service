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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("API тесты кошелька (RestAssured)")
class WalletApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String TEST_WALLET_ID = "123e4567-e89b-12d3-a456-426614174000";

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        RestAssured.defaultParser = Parser.JSON;

        jdbcTemplate.execute("DELETE FROM transactions");
        jdbcTemplate.execute("DELETE FROM wallets");

        jdbcTemplate.execute(String.format(
                "INSERT INTO wallets (id, balance) VALUES ('%s', 1000)",
                TEST_WALLET_ID
        ));
    }

    @Test
    @Order(1)
    @DisplayName("POST /api/v1/wallet - успешное пополнение (DEPOSIT)")
    void deposit_ShouldIncreaseBalance() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "DEPOSIT",
                    "amount": 500
                }
                """, TEST_WALLET_ID);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("walletId", equalTo(TEST_WALLET_ID))
                .body("balance", is(1500.0f));
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/v1/wallet - успешное снятие (WITHDRAW)")
    void withdraw_ShouldDecreaseBalance() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "WITHDRAW",
                    "amount": 300
                }
                """, TEST_WALLET_ID);

        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/v1/wallet")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("walletId", equalTo(TEST_WALLET_ID))
                .body("balance", is(700f));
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
                .body("walletId", equalTo(TEST_WALLET_ID))
                .body("balance", is(1000f));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка при недостатке средств (400)")
    void withdraw_InsufficientFunds_ShouldReturnError() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "WITHDRAW",
                    "amount": 10000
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
                .body("message", containsString("Недостаточно средств"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: кошелёк не найден (404)")
    void withdraw_WalletNotFound_ShouldReturn404() {
        String fakeId = "00000000-0000-0000-0000-000000000000";
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "WITHDRAW",
                    "amount": 100
                }
                """, fakeId);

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
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "INVALID",
                    "amount": 100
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
                .body("message", containsString("Неверный тип операции"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: отрицательная сумма (400)")
    void deposit_NegativeAmount_ShouldReturn400() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "DEPOSIT",
                    "amount": -100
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
                .body("message", containsString("amount должен быть положительным"));
    }

    @Test
    @DisplayName("POST /api/v1/wallet - ошибка: нулевая сумма (400)")
    void deposit_ZeroAmount_ShouldReturn400() {
        String requestBody = String.format("""
                {
                    "walletId": "%s",
                    "operationType": "DEPOSIT",
                    "amount": 0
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
                .body("message", containsString("amount обязателен"));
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
                .body("message", containsString("walletId обязателен"));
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
