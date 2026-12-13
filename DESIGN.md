# Inventory Management System

## Overview
This project stores information about the stock that an organisation holds. Admins manage products and users, and staff record stock in and out. This will use Spring Boot, MySQL, and Java.

---

## Roles
There will be two roles:
1) STAFF: This role is only allowed to view stock and record stock changes.
2) ADMIN: This role is allowed to add and delete product and everything else a STAFF does.

---

## Entities and fields

1) Product:

| Field | Type | Notes |
| --- | --- | --- |
| id | int | primary key, auto-generated | 
| name | text | required | 
| sku | text | a unique product code, e.g. LAP-001 | 
| price | decimal | must be greater than 0 | 
| quantity | int | current stock, never below 0 | 
| reorderLevel | int | when quantity falls below this, it counts as low stock | 
| category | link | which category it belongs to | 

2) Category:

| Field | Notes |
| --- | --- |
|id | primary key | 
|name | unique, e.g. "Electronics" | 

3) User:

|Field | Notes |
| --- | --- |
|id | primary key | 
|username | unique | 
|password | stored hashed, never as plain text | 
|role | ADMIN or STAFF |

4) StockMovement (every change to stock):

|Field | Notes |
| --- | --- |
|id | primary key | 
|product | which product changed | 
|type | IN (stock added) or OUT (stock removed) | 
|quantity | how many, always positive | 
|reason | e.g. "New delivery", "Sold", "Damaged" | 
|createdAt | when it happened | 
|createdBy | which user did it |

---

## Business Rules

1) A product's sku must be unique.
2) price must be greater than 0.
3) Stock can never go below 0: removing more than is available is rejected.
4) Every stock change creates a StockMovement record.
5) A product is low stock when quantity < reorderLevel.
6) Only an ADMIN can create users or create, update, or delete products. STAFF can view products, view movements, and record stock changes.
7) Decision: deletion is blocked (409) if the product has stock movements.
8) Decision: Insufficient stock returns 409 and changes nothing.
9) Decision: Movement attribution comes from the authenticated user rather than a request-supplied user ID.
10) SKU may contain only letters, digits and hyphens.

---

## Endpoints

|Method | URL | What it does | Who |
| --- | --- | --- | --- |
|POST | /products | add a product | ADMIN |
|GET | /products | list products | any logged-in user |
|GET | /products/{id} | one product | any logged-in user |
|PUT | /products/{id} | update a product | ADMIN |
|DELETE | /products/{id} | delete a product | ADMIN |
|POST | /products/{id}/stock-in | add stock | ADMIN, STAFF |
|POST | /products/{id}/stock-out | remove stock | ADMIN, STAFF |
|GET | /products/low-stock | quantity < reorderLevel, lowest quantity first | any logged-in user |
|GET | /products?name=...&category=... | name contains, category exact, both ignoring capitals; no match returns an empty list | any logged-in user |
|GET | /products/{id}/movements | stock history | any logged-in user |
|GET | /auth/me | current authenticated user & roles | any logged-in user |
|POST | /users | create a user | ADMIN |

---

## Structure
```
com.shubh.inventory
├── InventoryApplication.java
├── config/       ← AdminBootstrap, SecurityConfig, SecurityErrorHandler
├── controller/   ← AuthController, ProductController, StockController, UserController
├── service/      ← AppUserDetailsService, ProductService, StockService, UserService
├── repository/   ← CategoryRepository, ProductRepository, StockMovementRepository, UserRepository
├── model/        ← Category, MovementType, Product, Role, StockMovement, User
├── dto/          ← ApiError, CreateUserRequest, ProductRequest, ProductResponse, StockMovementResponse, StockRequest, UserResponse
└── exception/    ← DuplicateSkuException, DuplicateUsernameException, GlobalExceptionHandler, InsufficientStockException, InvalidProductException, InvalidStockRequestException, InvalidUserException, ProductInUseException, ProductNotFoundException
```

---

## Error responses
```json
{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "...",
  "path": "/products",
  "fieldErrors": []
}
```
| Status | Situations |
| --- | --- |
|400 | Invalid request fields or failed validation (e.g., non-positive price, negative reorder level, blank/over-length name or SKU, invalid stock quantity such as <= 0, missing/invalid category reference) |
|404 | Requested resource does not exist (e.g., product or category ID not found) |
|409 | Request conflicts with current data or state (e.g., duplicate SKU on create/update, deleting a product with stock movements, insufficient stock on stock-out) |

---

## Security

- **Authentication:** HTTP Basic over HTTPS (intended for TLS in production).
- **Password storage:** Passwords are hashed with BCrypt (`$2a$...`), never stored in plain text.
- **Session handling:** Stateless / API authentication (no session-based login flow).
- **401 vs 403:** `401 Unauthorized` means missing or invalid credentials; `403 Forbidden` means authenticated, but lacking the required role (`ADMIN` vs `STAFF`).
- **Initial admin:** Created on startup via bootstrap configuration (`app.bootstrap.admin.*`) when no initial admin exists yet.

---

## Testing

- **Coverage:** Service and controller logic for business rules 1, 2, 3, 5, 6, and 7, DTO/request validation, repository queries, and security access rules.
- **How to run:** Run `.\mvnw.cmd test` inside `inventory` (or `.\mvnw.cmd test "-Dtest=ClassName"` for one class), or run tests from VS Code's Testing view.
- **Database:** Repository and integration tests use an in-memory H2 database configured in `src/test/resources/application.properties` so tests stay isolated from MySQL.

---

## Author

Shubh Johri
KIIT University