# E-Commerce REST API
![CI](https://github.com/obadaghozlan/e-commerce-api/actions/workflows/ci.yml/badge.svg)

A REST API for an online shop. Customers register, log in, browse products and categories, place orders, and view their order history. Admins manage the catalogue and update order status.

## Live demo

**[Open the API in Swagger UI](https://e-commerce-api-zym0.onrender.com/swagger-ui/index.html)**

The demo runs on a free plan and sleeps when nobody uses it, so **the first request can take two to three minutes**. After that it responds normally.

1. Register with `POST /api/auth/register`. Use made-up details and a password you don't use anywhere else.
2. Log in with `POST /api/auth/login` and copy the token from the response.
3. Click **Authorize** and paste the token.
4. Browse the products with `GET /api/product/products` and place an order with `POST /api/orders/purchase`.

The admin endpoints return 403 for normal accounts. The AI description endpoint has no model available in the demo, so it only works when you run the project yourself.

## Tech stack

- Java 25, Spring Boot 4.1
- Spring Security with stateless JWT authentication (jjwt)
- Spring Data JPA / Hibernate, PostgreSQL
- Flyway for versioned database migrations
- Bean Validation, centralized error handling
- Spring AI with Ollama for generated product descriptions
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, MockMvc, Testcontainers (PostgreSQL)
- Docker and Docker Compose
- GitHub Actions for continuous integration
- Deployed on Render, with the database on Neon

## Features

- Register and log in; the API returns a signed JWT that expires after one hour
- Two roles, `USER` and `ADMIN`: anyone logged in can browse and buy, only admins can change products, categories and order status, and see all orders
- Products and categories with a many-to-many relationship
- Orders with stock checks, the price recorded at the time of purchase, and stock deducted in one transaction
- Optimistic locking on products, so two customers buying the last item at the same time cannot both succeed
- Safe retries when placing an order: sending the same `Idempotency-Key` twice creates one order, not two
- Soft delete for products: a deleted product disappears from the shop but stays in past orders
- Customers only see their own orders: asking for someone else's order returns 404, so it does not reveal that the order exists
- AI-generated product descriptions: an admin sends a product name and a few keywords and gets a suggested text to check. Nothing is saved automatically
- Prices stored as exact decimals (`BigDecimal` and `NUMERIC(10,2)`), so totals have no rounding errors
- Paginated and sorted lists (`pageNo` and `pageSize` query parameters, at most 50 items per page)
- Validated request bodies and consistent JSON error responses
- Versioned database schema managed by Flyway migrations
- Interactive API documentation with Swagger UI
- Automated build and tests on every push with GitHub Actions, and automatic deployment when they pass
- Public health endpoint (`/actuator/health`), used by the hosting platform to check the app

## Run with Docker

You only need Docker, with no Java or Maven installed.

1. Clone the repo:

   ```bash
   git clone https://github.com/obadaghozlan/e-commerce-api.git
   cd e-commerce-api
   ```

2. Create your `.env` file from the template and fill in the values:

   ```bash
   cp .env.example .env
   ```

   | Variable | Meaning |
   |---|---|
   | `DB_USERNAME` | Postgres user |
   | `DB_PASSWORD` | Postgres password (pick any) |
   | `JWT_SECRET` | Base64 string of at least 32 random bytes |

   Generate a secret on macOS / Linux:

   ```bash
   openssl rand -base64 32
   ```

   Or on Windows PowerShell:

   ```powershell
   [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
   ```

3. Start the app and database:

   ```bash
   docker compose up --build
   ```

The API is then available at `http://localhost:8080`, and Postgres at `localhost:5434` if you want to look at the data. Stop it with `Ctrl+C`; `docker compose down` removes the containers and keeps the data, and `docker compose down -v` also deletes the database.

## Run locally without Docker

Requirements: JDK 25 and a running PostgreSQL with an empty `e-commercedb` database. Flyway creates the tables on the first start.

```bash
export DB_PASSWORD=your-password
export JWT_SECRET=your-base64-secret
./mvnw spring-boot:run
```

On Windows PowerShell, use `$env:DB_PASSWORD = "..."` and `.\mvnw spring-boot:run`. You can also put the variables in a `.env` file in the project folder, which the app reads on startup. `DB_USERNAME` defaults to `postgres` and `DB_URL` to `jdbc:postgresql://localhost:5432/e-commercedb`.

## AI descriptions (optional)

The description endpoint uses a language model that runs on your own computer with [Ollama](https://ollama.com), so it needs no API key and costs nothing. Without Ollama, everything else in the shop still works.

1. Install Ollama from [ollama.com/download](https://ollama.com/download).
2. Download the model (about 3.4 GB):

   ```bash
   ollama pull gemma3:4b
   ```

3. Start the app as described above.

The app looks for Ollama at `http://localhost:11434`. In Docker Compose, `OLLAMA_URL` is set to `http://host.docker.internal:11434`, because `localhost` inside a container is the container itself. This address works with Docker Desktop on Windows and macOS; Docker on Linux needs extra setup.

## Create an admin

Every new account gets the `USER` role. To try the admin endpoints, register a user and promote it in the database:

```bash
docker compose exec postgres psql -U <DB_USERNAME> -d ecommercedb \
  -c "UPDATE _user SET role = 'ADMIN' WHERE username = 'your_username';"
```

Log in again afterwards, so the new role is in your token.

## API documentation

With the app running, open the interactive docs at **http://localhost:8080/swagger-ui.html**. The raw OpenAPI spec is at `http://localhost:8080/v3/api-docs`.

To try the protected endpoints in Swagger UI:

1. Call `POST /api/auth/register`, then `POST /api/auth/login`, and copy the `token` from the response.
2. Click **Authorize**, paste the token (without the `Bearer ` prefix), and confirm.
3. Call any endpoint.

## API overview

All endpoints except `/api/auth/**` and the Swagger pages need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Create an account |
| POST | `/api/auth/login` | Public | Log in, returns a JWT |
| GET | `/api/product/products?pageNo=0&pageSize=20` | Any | List products, paginated and sorted by name |
| POST | `/api/product/products` | Admin | Create a product |
| PUT | `/api/product/products/{id}` | Admin | Update a product |
| DELETE | `/api/product/products/{id}` | Admin | Remove a product from the shop (soft delete) |
| POST | `/api/product/description` | Admin | Suggest a product description with AI (see below) |
| GET | `/api/categories` | Any | List categories |
| POST | `/api/categories` | Admin | Create a category |
| PUT | `/api/categories/{id}` | Admin | Update a category |
| DELETE | `/api/categories/{id}` | Admin | Delete a category and unlink it from its products |
| POST | `/api/orders/purchase` | Any | Place an order (optional `Idempotency-Key` header, see below) |
| GET | `/api/orders/my-orders?pageNo=0&pageSize=20` | Any | List your orders, newest first |
| GET | `/api/orders/{id}` | Any | Get one of your orders by id |
| GET | `/api/orders?pageNo=0&pageSize=20` | Admin | List all orders from every customer, newest first, each with its username |
| PUT | `/api/orders/{id}/status` | Admin | Update an order's status |

Order statuses are `PREPARATION`, `TRANSIT`, `DELAY`, `DELIVERED` and `RETURNED`.

### Example

Register and log in (the password needs at least 12 characters):

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Test","lastName":"User","email":"test@example.com","username":"testuser","password":"password1234"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password1234"}'
```

Place an order with the returned token:

```bash
curl -X POST http://localhost:8080/api/orders/purchase \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      {"productId": 1, "quantity": 2},
      {"productId": 3, "quantity": 1}
    ]
  }'
```

#### Safe retries

If the connection drops, the client can't tell whether its order went through. To retry safely, send an `Idempotency-Key` header with a UUID, and use the same key again for the retry:

```bash
curl -X POST http://localhost:8080/api/orders/purchase \
  -H "Authorization: Bearer <token>" \
  -H "Idempotency-Key: 7f3c1a52-9d4e-4b8a-a1c6-2e5f80b9d713" \
  -H "Content-Type: application/json" \
  -d '{"items": [{"productId": 1, "quantity": 2}]}'
```

- The first request places the order. Repeating it with the same key returns that order, and stock is only deducted once.
- Use a new key for every new order. A repeated key returns the first order, even if the items are different.
- Keys belong to one user, so two customers can use the same key without affecting each other.
- If two requests with the same key arrive at the same moment, a unique constraint in the database lets only one through. The other may get a 409 and can simply retry.
- The header is optional. Without it, every request places a new order.

#### AI product descriptions

```bash
curl -X POST http://localhost:8080/api/product/description \
  -H "Authorization: Bearer <admin-token>" \
  -H "Content-Type: application/json" \
  -d '{"productName": "Desk Lamp", "keywords": "LED, dimmable, black"}'
```

```json
{
  "description": "This sleek black desk lamp features energy-efficient LED technology. Enjoy adjustable brightness with its convenient dimmable settings."
}
```

- The text is only a suggestion. In this real answer, the model added "energy-efficient" although it was told to use only the given facts, so an admin checks the text before using it to create a product.
- If the model can't be reached or takes longer than 30 seconds, the app tries once more and then returns 503, so the admin can write the text by hand.

#### Paginated lists

List responses are paginated:

```json
{
  "content": [ { "id": 1, "productName": "Bottle", "productPrice": 10.0, "...": "..." } ],
  "page": { "size": 20, "number": 0, "totalElements": 45, "totalPages": 3 }
}
```

### Errors

Errors come back as JSON in the form `{"message": "...", "status": 400}`:

| Status | When |
|---|---|
| 400 | Validation failed, malformed JSON, wrong parameter type, or not enough stock |
| 401 | Missing or invalid token, or wrong credentials |
| 403 | Logged in, but not an admin |
| 404 | Resource not found, or an order that belongs to another user |
| 409 | Username or email already taken, or the data changed at the same time (try again) |
| 503 | The AI model is not available, or took too long |

## Tests

```bash
./mvnw test
```

The tests need Docker to be running, because the database tests start a temporary PostgreSQL container.

- **Service tests** use Mockito and need no database
- **Controller tests** use MockMvc with the real security rules
- **Database and full application tests** use [Testcontainers](https://testcontainers.com): they run on PostgreSQL 17 with the schema built by the Flyway migrations, the same as the real application

The containers are separate from the Docker Compose database, so the tests never touch your data. The same tests run on every push in GitHub Actions.

## Database migrations

The schema is managed by Flyway. Migrations live in `src/main/resources/db/migration` as `V1__init.sql`, `V2__...sql`, and so on, and run automatically on startup. Hibernate runs with `ddl-auto=validate`, so it only checks that the entities match the schema and never changes it. To change the schema, add a new migration file and never edit one that has already been applied.

## Project structure

```
src/main/java/com/e_commerce/rest
├── controller/    REST endpoints
├── services/      business logic
├── repositories/  Spring Data JPA repositories
├── entity/        JPA entities
├── dto/           request and response objects
├── security/      JWT filter, utilities, security config
├── config/        OpenAPI (Swagger) config
└── exception/     custom exceptions and global handler
```

## Roadmap

- Order notifications through a message broker
