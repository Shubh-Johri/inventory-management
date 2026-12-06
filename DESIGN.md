# Inventory Management System

## Overview
This project stores information about the stock that a organisation holds. Admins manage products and users, and staff record stock in and out. This will use Spring Boot, MySQL, and Java.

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
6) Only an ADMIN can delete a product or create users. STAFF can view products and record stock changes.
7) Decision: deletion is blocked (409) if the product has stock movements.
8) Decision: Insufficient stock returns 409 and changes nothing.
9) Decision: Movement user comes from the request until login exists (Day 29).

---

## Planned Endpoints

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
|POST | /auth/login | log in | anyone |

---

## Structure
```
com.shubh.inventory
├── InventoryApplication.java
├── controller/       ← ProductController, AuthController
├── service/          ← ProductService, StockService
├── repository/       ← ProductRepository, CategoryRepository, ...
├── model/            ← Product, Category, User, StockMovement
├── exception/        ← ProductNotFoundException, InsufficientStockException
└── config/           ← security settings
```

---

## Error responses
```

json
{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "...",
  "path": "/products"
}

```
| Status | Situations |
| --- | --- |
|400 | Invalid request fields or failed validation (e.g., non-positive price, negative reorder level, blank/over-length name or SKU, invalid stock quantity such as <= 0, missing/invalid category reference) |
|404 | Requested resource does not exist (e.g., product or category ID not found) |
|409 | Request conflicts with current data or state (e.g., duplicate SKU on create/update, deleting a product with stock movements, insufficient stock on stock-out) |

---

## Author

Shubh Johri
KIIT University