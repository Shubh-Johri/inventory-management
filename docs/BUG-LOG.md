# Bug Log

Findings from testing the Inventory API (JUnit tests and the Postman collection).

**Severity:** High = security problem, data loss, or a core feature broken. Medium = wrong behaviour. Low = cosmetic or minor.

| ID | Found by | What I did | Expected | Actual | Severity | Fix | Test added | Retested |
|---|---|---|---|---|---|---|---|---|
| BUG-1 | JUnit | `POST /products` (any body) after adding `@Pattern` for the SKU | `201 Created`, or `400 Bad Request` for an invalid body | `500` on every request: `@Pattern` was placed on `reorderLevel` (`Integer`), causing a runtime validation failure (`HV000030`) | High (create and update endpoints were broken) | Moved `@Pattern` to `sku` in `ProductRequest` | `RequestValidationTest.skuWithOtherCharacters_isRejected` | Yes (`mvn test` passing) |
| BUG-2 | Postman C15 | `POST /products` with `"sku":"A B"` and `"A<B>"` | Rejected with `400 Bad Request` | Accepted with `201 Created` (spaces and symbols allowed) | Low | Added `@Pattern` allowing only letters, digits, and hyphens | `RequestValidationTest.skuWithOtherCharacters_isRejected` | Yes |
| BUG-3 | Postman D6 (request 12) | `POST /products/11/stock-out` with `"quantity":1.5` | Rejected with `400 Bad Request` (stock quantities must be whole numbers) | `200 OK`; product `11` ended at `"quantity":4` and the latest movement (`id: 35`, `2026-12-12T00:37:19`) recorded `"type":"OUT"` with `"quantity":1` (truncated from `1.5`) | Medium (audit trail records a whole quantity from a decimal input) | Open: not fixed yet | None | No |
| BUG-4 | README screenshot check | Sent blank SKU (`""`) when preparing `validation-errors.png` | Single validation error (`"SKU is required"`) | Two messages (`"SKU is required"` and `"SKU may contain only letters, digits and hyphens"`) because `@Pattern` used `+` instead of `*` | Low | Changed `+` to `*` in `@Pattern` on `sku` in `ProductRequest` | `RequestValidationTest.blankSku_reportsOnlyTheRequiredMessage` | Yes |

## Decisions on unclear cases

| Case | What I decided | Why |
|---|---|---|
| SKU with spaces or symbols | Reject values outside letters, digits, and hyphens | Avoids near-duplicate SKUs like `LAP 001` and `LAP-001` |
| Decimal stock quantity (`"quantity": 1.5`) | Quantities must be whole integers and rejected with `400 Bad Request` | Prevents silent coercion/truncation from recording a quantity the caller did not send |

## Lessons

- A validation annotation on the wrong field type can fail at runtime rather than at compile time.
- Test setups and entity/configuration wiring must be verified against real execution so checks don't pass vacuously.

## Known limitations (not bugs)

- `GET /products` has no pagination, so large datasets would be slow.
- There is no rate limiting or lock-out on failed login attempts.
- HTTP Basic sends credentials with each request, so production deployments require HTTPS.
- Automated tests run against H2 rather than MySQL, so MySQL-specific `CHECK` constraints in `docs/schema.sql` are not exercised by H2 alone.