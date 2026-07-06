# Cloud Storage — Дипломный проект

REST API сервис облачного хранилища файлов. Пользователи могут загружать, скачивать, переименовывать и удалять файлы через веб-интерфейс.

## Стек технологий

- **Java 25**
- **Spring Boot 4.1** — основной фреймворк
- **Spring Security** — токен-авторизация
- **Spring Data JPA / Hibernate** — работа с БД
- **PostgreSQL 16** — база данных
- **Liquibase** — миграции схемы БД
- **Lombok** — устранение boilerplate-кода
- **Docker / Docker Compose** — контейнеризация
- **JUnit 5 + Mockito** — unit-тесты
- **Testcontainers** — интеграционные тесты

## Архитектура

```
FRONT (Vue.js) → Backend (Spring Boot) → PostgreSQL
                                       → File Storage (disk volume)
```

Авторизация реализована через кастомный токен в заголовке `auth-token`. При логине генерируется UUID-токен, который хранится в таблице `tokens` в БД. Каждый запрос (кроме `/login`) проверяется через `TokenAuthFilter`.

## Структура проекта

```
src/
├── main/
│   ├── java/com/example/diplom/
│   │   ├── config/          # StorageProperties, CorsProperties, WebConfig, PasswordEncoderConfig
│   │   ├── controller/      # AuthController, FileController
│   │   ├── dto/             # LoginRequest, LoginResponse, FileResponse, RenameFileRequest, ErrorResponse
│   │   ├── entity/          # User, Token, FileEntity
│   │   ├── exception/       # UnauthorizedException, BadRequestException, GlobalExceptionHandler
│   │   ├── repository/      # UserRepository, TokenRepository, FileRepository
│   │   ├── security/        # TokenAuthFilter, SecurityConfig
│   │   └── service/         # AuthService, FileService
│   └── resources/
│       ├── application.yml
│       └── db/changelog/    # Liquibase миграции
└── test/
    ├── java/com/example/diplom/
    │   ├── service/         # AuthServiceTest, FileServiceTest (Mockito)
    │   └── testContainer/   # AuthIntegrationTest (Testcontainers)
```

## Схема базы данных

```
users          tokens              files
------         -------             ------
id (PK)        id (PK)             id (PK)
login          token               user_id (FK → users)
password_hash  user_id (FK)        filename
               created_at          storage_name
                                   size
                                   content_type
                                   created_at
```

## Требования

- **Java 25**
- **Docker** и **Docker Compose**
- **Node.js** (для запуска фронтенда)

## Быстрый старт

### 1. Клонировать репозиторий

```bash
git clone <url>
cd diplom
```

### 2. Запустить бэкенд через Docker Compose

```bash
docker-compose up -d --build
```

Команда запустит два контейнера:
- `cloud-postgres` — PostgreSQL на порту `5432`
- `cloud-backend` — Spring Boot приложение на порту `8080`

Liquibase автоматически создаст схему БД и тестового пользователя при первом запуске.

### 3. Запустить фронтенд

```bash
git clone https://github.com/netology-code/jd-homeworks.git
cd jd-homeworks/diploma/netology-diplom-frontend
echo "VUE_APP_BASE_URL=http://localhost:8080/cloud" > .env
npm install
npm run serve
```

Фронтенд запустится на `http://localhost:8081`.

### 4. Открыть в браузере

```
http://localhost:8081
```

Тестовые учётные данные:
- Email: `user@example.com`
- Пароль: `password`

## API

Base URL: `http://localhost:8080/cloud`

| Метод | Путь | Описание | Авторизация |
|-------|------|----------|-------------|
| POST | `/login` | Авторизация | Нет |
| POST | `/logout` | Выход | auth-token |
| GET | `/list` | Список файлов | auth-token |
| POST | `/file` | Загрузка файла | auth-token |
| GET | `/file` | Скачивание файла | auth-token |
| PUT | `/file` | Переименование файла | auth-token |
| DELETE | `/file` | Удаление файла | auth-token |

### Примеры запросов

**Логин:**
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/cloud/login \
  -H "Content-Type: application/json" \
  -d '{"login":"user@example.com","password":"password"}' \
  | jq -r '.["auth-token"]')

echo $TOKEN
```

**Загрузка файла:**
```bash
echo "hello" > test.txt

curl -X POST "http://localhost:8080/cloud/file?filename=test.txt" \
  -H "auth-token: $TOKEN" \
  -F "file=@test.txt"
```

**Список файлов:**
```bash
curl http://localhost:8080/cloud/list \
  -H "auth-token: $TOKEN"
```

**Скачивание файла:**
```bash
curl "http://localhost:8080/cloud/file?filename=test.txt" \
  -H "auth-token: $TOKEN" \
  --output downloaded.txt
```

**Переименование:**
```bash
curl -X PUT "http://localhost:8080/cloud/file?filename=test.txt" \
  -H "auth-token: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"renamed.txt"}'
```

**Удаление:**
```bash
curl -X DELETE "http://localhost:8080/cloud/file?filename=renamed.txt" \
  -H "auth-token: $TOKEN"
```

**Логаут:**
```bash
curl -X POST http://localhost:8080/cloud/logout \
  -H "auth-token: $TOKEN"
```

## Настройка

Все параметры вынесены в `src/main/resources/application.yml`:

```yaml
server:
  port: 8080
  servlet:
    context-path: /cloud

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/clouddb
    username: clouduser
    password: cloudpassword

storage:
  location: ./uploaded-files   # директория для хранения файлов

cors:
  allowed-origin: http://localhost:8081   # адрес фронтенда
```

При запуске через Docker Compose параметры переопределяются через переменные окружения в `docker-compose.yml`.

## Запуск тестов

```bash
./gradlew test
```

Тесты включают:
- **Unit-тесты** (`AuthServiceTest`, `FileServiceTest`) — изолированное тестирование бизнес-логики с Mockito, без запуска Spring-контекста
- **Интеграционные тесты** (`AuthIntegrationTest`) — полный цикл авторизации через MockMvc с реальной БД (Testcontainers автоматически поднимает PostgreSQL в Docker на время тестов)

## Остановка

```bash
docker-compose down        # остановить контейнеры (данные сохраняются)
docker-compose down -v     # остановить и удалить все данные
```
