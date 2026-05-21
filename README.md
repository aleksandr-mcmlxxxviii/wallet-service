# Wallet Service
Сервис для управления кошельками: пополнение, снятие средств и проверка баланса.
---

## Быстрый старт

### Требования
- Docker Desktop 4.35.1 (173168)
- Java 17
- Apache Maven 3.9.9

### Сборка и запуск
### Примечание - в приведенных командах curl применимо для использования в CMD ОС windows
## 1. Сборка приложения и прогон тестов
### Сборка + тесты (тесты должны пройти успешно)
```
mvn clean package
```
### Если нужно пропустить тесты
```
mvn clean package -DskipTests
```
## 2. Запуск через Docker Compose
### Запуск с профилем dev
```
docker-compose --env-file .env.dev up --build -d
```
### Запуск с профилем prod
```
docker-compose --env-file .env.prod up --build -d
```
# Шаг 3 стоит пропустить, он лишь демонстрирует запуск приложения вне контейнера
## 3. Локальный запуск приложения, не БД 
### Запуск с профилем dev
```
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```
### Запуск с профилем prod
```
mvn spring-boot:run "-Dspring-boot.run.profiles=prod"
```
## 4. Создание тестового кошелька
### Подключение к БД
```
docker exec -it wallet-db-dev psql -U user -d wallet_db
```
### Создание кошелька
```sql
INSERT INTO wallets (id, balance)
VALUES ('123e4567-e89b-12d3-a456-426614174000', 1000)
ON CONFLICT (id) DO NOTHING;
```
### Выход
```
\q
```
## 5. Проверка работы кошелька
### Через Swagger UI
#### http://localhost:8080/swagger-ui/index.html
#### Получение баланса:
ID кошелька: 
```text
123e4567-e89b-12d3-a456-426614174000
```
#### Пополнение кошелька:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "DEPOSIT",
    "amount": 500
}
```
#### Снятие средств:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "WITHDRAW",
    "amount": 300
}
```
### Обработка ошибок:
#### Неверный UUID:
ID кошелька:
```text
uuid
```
#### Кошелек не найден:
ID кошелька: 
```text
99999999-9999-9999-9999-999999999999
```
#### Неверный JSON:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "DEPOSIT"
}
```
#### Отрицательная сумма:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "DEPOSIT",
    "amount": -100
}
```
#### Неверный тип операции:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "INVALID",
    "amount": 100
}
```
#### Недостаточно средств (попытка снять больше чем есть):
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "WITHDRAW",
    "amount": 10000
}
```
#### Сумма пополнения меньше минимально допустимой:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "DEPOSIT",
    "amount": 5
}
```

## 6. Управление бизнес-параметрами
### Изменение параметров через application-override.yml
параметр min-deposit: минимальная сумма пополнения
```text
app:
  business:
    min-deposit: 5
    max-deposit: 100000
    min-withdraw: 5
    max-withdraw: 10000
    maintenance-mode: false
    transaction-timeout-seconds: 30
```
### Применить изменения без перезапуска
```
curl -X POST http://localhost:8080/actuator/refresh
```
### Проверить, что изменения применились
Выполнить шаг (Обработка ошибок: -> Сумма пополнения меньше минимально допустимой).
Теперь ответ должен быть успешным (200 OK)

## 7. Изменение конфигурации приложения (уровни логирования через переменные окружения)
### Проверить, текущие уровни логирования
```
curl http://localhost:8080/actuator/loggers/org.example.walletservice
```
### Изменить уровни логирования в .env.dev
```text
JPA_SHOW_SQL=false
LOG_LEVEL=WARN
LOG_LEVEL_ROOT=WARN
```
### Перезапусть контейнеры:
```
docker-compose --env-file .env.dev down
```
```
docker-compose --env-file .env.dev up -d
```
или
```
docker-compose --env-file .env.dev up -d --force-recreate
```
### Проверить, текущие уровни логирования
```
curl http://localhost:8080/actuator/loggers/org.example.walletservice
```
### Выполнить запрос на пополнение баланса, убедится в отсутствии вывода SQL

## 8. Изменение конфигурации PostgreSQL без перезапуска контейнера
### Текущие параметры БД
```
docker exec -it wallet-db-dev psql -U user -d wallet_db -c "SHOW log_connections;"
```
### Меняем параметры БД в postgresql.conf
```
log_connections = on
```
### Применить изменения без перезапуска контейнера:
```
docker exec -it wallet-db-dev psql -U user -d wallet_db -c "SELECT pg_reload_conf();"
```
### Проверить, что изменения применились:
```
docker exec -it wallet-db-dev psql -U user -d wallet_db -c "SHOW log_connections;"
```
## 9. Нагрузочное тестирование
### Установка Apache Bench (ab)
**Windows:**
1. Скачать Apache HTTP Server с [apachelounge.com](https://www.apachelounge.com/download/)
2. Распаковать в `C:\Apache24`
3. Добавить `C:\Apache24\bin` в переменную окружения PATH

**Проверка установки:**
```bash
ab -V
```
### Создать файл deposit.json в корне проекта:
```json
{
    "walletId": "123e4567-e89b-12d3-a456-426614174000",
    "operationType": "DEPOSIT",
    "amount": 10
}
```
### Запуск нагрузочного теста на получение баланса
```cmd
ab -n 1000 -c 100 http://localhost:8080/api/v1/wallets/123e4567-e89b-12d3-a456-426614174000
```
### Запуск нагрузочного теста на пополнение баланса
```cmd
ab -n 1000 -c 100 -p deposit.json -T application/json http://localhost:8080/api/v1/wallet
```
