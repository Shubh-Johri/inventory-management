# Inventory Management System

A REST API for tracking stock in a shop or warehouse: products, stock movements with a full audit trail, low-stock alerts and role-based access (ADMIN and STAFF). Built with Java, Spring Boot and MySQL.

![All 75 automated tests passing](docs/screenshots/tests-passing.png)

## Features

- **Products:** create, view, update and delete (ADMIN only), with unique SKUs and validated prices
- **Stock in / stock out:** every change is recorded as a stock movement (who, when, how many, why), and stock can never go below 0
- **Safe under concurrency:** the product row is locked while stock changes, so two simultaneous requests cannot oversell
- **Search and filter:** by name (contains, case-insensitive) and by category
- **Low-stock alerts:** `GET /products/low-stock` lists products below their reorder level, most urgent first
- **Authentication and roles:** HTTP Basic, BCrypt-hashed passwords, ADMIN and STAFF roles
- **Consistent errors:** every error uses one JSON format and never exposes a stack trace
- **Tested:** 75 automated tests (unit, web layer and integration)

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.2 (Web, Data JPA, Security, Validation) |
| Database | MySQL 8 |
| Build | Maven (wrapper included) |
| Testing | JUnit, Mockito, MockMvc, Spring Security Test, H2 (in-memory, tests only) |

## Architecture

```
Request -> Security filters -> Controller -> Service -> Repository -> MySQL
                                   |
                     GlobalExceptionHandler (one error format)
```

- **Controller:** receives the request and returns the response and status code
- **Service:** holds the business rules (unique SKU, stock never below 0, and so on)
- **Repository:** Spring Data JPA interfaces that talk to the database

```
inventory/src/main/java/com/shubh/inventory/
├── config/       security rules, 401/403 writer, first-admin setup
├── controller/   ProductController, StockController, UserController, AuthController
├── service/      ProductService, StockService, UserService
├── repository/   Spring Data JPA interfaces
├── model/        JPA entities and enums
├── dto/          request and response objects
└── exception/    custom exceptions and GlobalExceptionHandler
```

## Database

```mermaid
erDiagram
    CATEGORIES |o--o{ PRODUCTS : "groups"
    PRODUCTS ||--o{ STOCK_MOVEMENTS : "has"
    USERS ||--o{ STOCK_MOVEMENTS : "records"
    CATEGORIES {
        int id PK
        varchar name UK
    }
    USERS {
        int id PK
        varchar username UK
        varchar password "BCrypt hash"
        varchar role "ADMIN or STAFF"
    }
    PRODUCTS {
        int id PK
        varchar name
        varchar sku UK
        decimal price
        int quantity
        int reorder_level
        int category_id FK
    }
    STOCK_MOVEMENTS {
        int id PK
        int product_id FK
        int user_id FK
        varchar type "IN or OUT"
        int quantity
        varchar reason
        timestamp created_at
    }
```

The full SQL, including `CHECK`, `UNIQUE` and foreign-key constraints, is in [`docs/schema.sql`](docs/schema.sql).

## Getting started

**Prerequisites:** JDK 17+ (JDK 20.0.1 used locally), MySQL 8, Git. Maven is included through the wrapper.

**1. Clone**
```bash
git clone https://github.com/Shubh-Johri/inventory-management.git
cd inventory-management
```

**2. Create the database and a database user**
```bash
mysql -u root -p -e "source docs/schema.sql"
```
```sql
CREATE USER 'inventory_user'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL PRIVILEGES ON inventory_db.* TO 'inventory_user'@'localhost';
```

**3. Configure your passwords** (this file is ignored by Git)
```bash
cd inventory/src/main/resources
cp application-local.properties.example application-local.properties    # Windows: copy ...
```
Edit `application-local.properties` and set the database password and the first admin's username and password.

**4. Run**
```bash
cd ../../..
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```
The API starts on `http://localhost:8081`. The log should say `Created initial admin user 'admin'`.

**5. Try it**
```bash
curl -u admin:YOUR_PASSWORD http://localhost:8081/auth/me
```
(On Windows PowerShell, use `curl.exe`.)

**Run the tests** (no MySQL needed, they use an in-memory database):
```bash
./mvnw test
```

## API documentation

All endpoints need HTTP Basic credentials. Without them the API returns **401**, and with the wrong role it returns **403**.

| Method | URL | Role | Success | Errors |
|---|---|---|---|---|
| GET | `/auth/me` | any | 200 | 401 |
| POST | `/users` | ADMIN | 201 | 400, 403, 409 |
| GET | `/products?name=&category=` | any | 200 | 401 |
| GET | `/products/{id}` | any | 200 | 404 |
| GET | `/products/low-stock` | any | 200 | 401 |
| GET | `/products/{id}/movements` | any | 200 | 404 |
| POST | `/products` | ADMIN | 201 | 400, 403, 409 |
| PUT | `/products/{id}` | ADMIN | 200 | 400, 403, 404, 409 |
| DELETE | `/products/{id}` | ADMIN | 204 | 403, 404, 409 |
| POST | `/products/{id}/stock-in` | ADMIN, STAFF | 200 | 400, 404 |
| POST | `/products/{id}/stock-out` | ADMIN, STAFF | 200 | 400, 404, 409 |

**Example: create a product** (`POST /products`, ADMIN)
```json
{ "name": "Wireless Mouse", "sku": "mou-001", "price": 599.50, "reorderLevel": 10, "categoryId": 2 }
```
Response `201 Created`:
```json
{
  "id": 3, "name": "Wireless Mouse", "sku": "MOU-001", "price": 599.50,
  "quantity": 0, "reorderLevel": 10, "categoryName": "Accessories", "lowStock": true
}
```
New products start at quantity 0. Stock only arrives through stock-in, so every unit has a history.

**Example: remove stock** (`POST /products/3/stock-out`)
```json
{ "quantity": 4, "reason": "Sold" }
```
If only 3 are available, nothing changes and the response is `409 Conflict`:
```json
{
  "timestamp": "2026-12-10T11:43:21Z",
  "status": 409,
  "error": "Conflict",
  "message": "Insufficient stock: 3 available, 4 requested",
  "path": "/products/3/stock-out",
  "fieldErrors": []
}
```

**Validation errors list every problem at once** (`400 Bad Request`):
```json
{
  "status": 400, "error": "Bad Request", "message": "Validation failed", "path": "/products",
  "fieldErrors": [
    { "field": "sku", "message": "SKU is required" },
    { "field": "price", "message": "Price is required" }
  ]
}
```

| Status | Meaning in this API |
|---|---|
| 400 | the request itself is invalid (format, missing field, unknown category) |
| 401 | no credentials, or wrong ones |
| 403 | logged in, but your role is not allowed |
| 404 | the product does not exist |
| 409 | a valid request that clashes with current data (duplicate SKU, not enough stock, product has history) |

## Design decisions

- **Stock changes only through movements.** `quantity` is a running total, and every change leaves a movement row, so you can always answer "why is this number what it is?"
- **Row locking.** `findByIdForUpdate` uses a pessimistic lock (`SELECT ... FOR UPDATE`), so two staff removing the same stock at once cannot both succeed.
- **Two layers of rules.** Java checks give clear messages (409 with the numbers), and database constraints (`CHECK`, `UNIQUE`, foreign keys) are the safety net.
- **DTOs, not entities.** The API never exposes entities, so a password hash cannot leak and callers cannot set fields such as `quantity`.
- **`BigDecimal` for money**, and stock arithmetic is done in `long` before an overflow check.
- **One error format.** `GlobalExceptionHandler` handles every failure. An unexpected error returns a generic 500 and logs the details server-side.
- **The user on a movement comes from the login**, never from the request body.

## Testing

75 automated tests:
- **Unit tests (Mockito):** the service rules, including "a rejected stock-out leaves no trace"
- **Boundary tests:** low stock is strictly `quantity < reorderLevel`, and validation limits are tested at the edge
- **Web-layer tests (MockMvc):** status codes and the error format
- **Integration tests (H2):** the real queries and the security rules (401, 403, roles)

Known gap: tests run on H2, which does not include the hand-written MySQL `CHECK` constraints from `docs/schema.sql`.

## Known limitations and next steps

- `GET /products` has no pagination
- No limit on failed login attempts
- HTTP Basic sends credentials on every request, so it must run over HTTPS when deployed
- Decimal stock quantities are accepted and truncated (see BUG-3).
- Next: deployment

## Screenshots

**Postman Runner: API checks passing**
![Postman Runner results for the Inventory API collection](docs/screenshots/runner-results.png)

**401 without a login, 403 for the wrong role**
![A 403 Forbidden for a STAFF user creating a product, and a 401 Unauthorized without credentials](docs/screenshots/unauthorized-vs-forbidden.png)

**Not enough stock: 409, and nothing changes**
![409 Conflict with the message Insufficient stock: 3 available, 7 requested](docs/screenshots/stock-out-conflict.png)

**Low-stock alerts**
![Low-stock products with the lowStock flag set to true](docs/screenshots/low-stock.png)

**Validation errors are listed all at once**
![400 Bad Request with a list of field errors](docs/screenshots/validation-errors.png)

## Author

Shubh Johri, KIIT University. See also [`DESIGN.md`](DESIGN.md) for the original design notes and [`docs/BUG-LOG.md`](docs/BUG-LOG.md) for what testing found.