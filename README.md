# E-Commerce REST API
![CI](https://github.com/obadaghozlan/e-commerce-api/actions/workflows/ci.yml/badge.svg)

A RESTful e-commerce backend built with Spring Boot. Includes JWT authentication, role-based access control, product and category management, and a full order placement flow with stock validation.

---

## Tech Stack

- Java 25
- Spring Boot 4.1.1
- Spring Security with JWT (jjwt 0.12.6)
- Spring Data JPA / Hibernate
- PostgreSQL 18
- Lombok

---

## Features

- Stateless JWT authentication with 1-hour token expiration
- Role-based access control — `ADMIN` and `USER` roles enforced at the endpoint level
- Full CRUD for products and categories (write operations restricted to admins)
- Many-to-many relationship between products and categories
- Order placement with stock availability checks, price snapshot at purchase time, and automatic stock deduction — all wrapped in a transaction
- Users can only view their own order history
- Consistent JSON error responses via a global exception handler

---

## Getting Started

### Prerequisites

- Java 25+
- PostgreSQL running locally
- Maven

### Setup

1. Clone the repository

   ```bash
   git clone https://github.com/YOUR_USERNAME/e-commerce-api.git
   cd e-commerce-api/rest
   ```

2. Copy the example properties file and fill in your values

   ```bash
   cp src/main/resources/application.properties.example src/main/resources/application.properties
   ```

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/YOUR_DB_NAME
   spring.datasource.username=YOUR_DB_USERNAME
   spring.datasource.password=YOUR_DB_PASSWORD
   jwt.secret=YOUR_BASE64_JWT_SECRET
   ```

3. Create the database

   ```sql
   CREATE DATABASE e-commercedb;
   ```

   Hibernate will auto-create all tables on first run.

4. Run the application

   ```bash
   ./mvnw spring-boot:run
   ```

   The API runs on `http://localhost:8080`.

5. Create an admin account

   Register a user normally through the API, then promote them in the database:

   ```sql
   UPDATE _user SET role = 'ADMIN' WHERE username = 'your_username';
   ```

---

## API Endpoints

### Authentication (public)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Login and get a JWT token |

### Products

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/api/product/products` | Any | Get all products |
| POST | `/api/product/products` | Admin | Create a product |
| PUT | `/api/product/products` | Admin | Update a product |
| DELETE | `/api/product/products/{id}` | Admin | Delete a product |

### Categories

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/api/categories` | Any | Get all categories |
| POST | `/api/categories` | Admin | Create a category |
| PUT | `/api/categories/{id}` | Admin | Update a category |
| DELETE | `/api/categories/{id}` | Admin | Delete a category |

### Orders

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/api/orders/my-orders` | Any | Get your own orders |
| POST | `/api/orders/purchase` | Any | Place an order |
| PUT | `/api/orders/orders/{id}/status` | Admin | Update order status |

---

## Authentication

All protected endpoints require a Bearer token in the Authorization header:

```
Authorization: Bearer <your_jwt_token>
```

---

## Placing an Order

```json
POST /api/orders/purchase

{
    "items": [
        { "productId": 1, "quantity": 2 },
        { "productId": 3, "quantity": 1 }
    ]
}
```

The server validates stock, records the price at the time of purchase, deducts stock atomically, and returns the full order summary.

---

## Error Responses

All errors follow the same structure:

```json
{
    "message": "Product not found",
    "status": 404
}
```

| Status | Meaning |
|---|---|
| 400 | Bad request (e.g. insufficient stock) |
| 403 | Forbidden (wrong role) |
| 404 | Resource not found |
| 500 | Unexpected server error |
