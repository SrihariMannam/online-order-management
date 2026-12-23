# Online Order Management System

## Project overview

A Java 21 / Spring Boot 4 REST application for customer, product, order, and order-lifecycle management. The shared workspace currently contains complete Product and exception implementations, while several Customer, Order, DTO, Repository, Controller, and Service files are still package-only placeholders. The lifecycle work in this branch assumes the shared team contracts described below; finish integration after those modules have been populated.

## Architecture

The intended layered design is:

- **Controller** — HTTP routing, request validation, and response delegation.
- **Service** — order creation/query behavior, discount calculation, lifecycle rules, and transactional stock operations.
- **Repository** — Spring Data JPA persistence and pessimistic row locks.
- **Entity** — Customer, Product, Order, and OrderItem persistence model.
- **DTO** — validated request models and API response models.
- **Exception handling** — shared 404 and 409 responses via `ResourceNotFoundException` and `ConflictException`.

Lifecycle endpoints delegate to `OrderLifecycleService`. Its cancellation code locks the order first and then locks the distinct product rows in ascending product ID order. It updates stock and order status in one transaction. Historical item prices and order totals are not recalculated during cancellation.

## Technology stack

- Java 21
- Spring Boot 4.x and Spring MVC
- Spring Data JPA / Hibernate
- H2 in-memory database
- Jakarta Bean Validation
- Maven Wrapper
- JUnit 5, Mockito, Spring MVC test support
- JaCoCo (configuration is in `pom.xml`)

## Setup and run

Prerequisites: JDK 21. From the repository root in PowerShell:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

The configured server port is `8080`. H2 is in-memory and configured to initialize schema from Hibernate and then run `src/main/resources/data.sql`. The H2 console is enabled by the existing application configuration.

## API endpoints

The lifecycle routes implemented by Member 4 are:

| Method | Path | Purpose |
| --- | --- | --- |
| `PATCH` | `/api/orders/{id}/status` | Change status through a valid lifecycle transition; requesting `CANCELLED` uses the same cancellation/restoration path as the cancel endpoint. |
| `POST` | `/api/orders/{id}/cancel` | Cancel a PLACED or PAID order and restore its stock. |

Customer, product, order-placement, order-search, pagination, and sorting routes must be copied into this table from the other members' completed controller mappings. Those controller files are placeholders in the current shared workspace, so their exact methods and query parameter names cannot yet be verified.

### Sample lifecycle requests

Set an order to PAID:

```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/api/orders/1/status `
  -ContentType 'application/json' -Body '{"status":"PAID"}'
```

Cancel an order:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/orders/1/cancel
```

`status` is required and must be an `OrderStatus` enum value. Unsupported transitions return HTTP 409; an unknown order returns HTTP 404; an invalid/missing request status returns HTTP 400.

## Discount rules

The discount configuration and service files are placeholders in the current workspace. Therefore no threshold, percentage, stacking rule, or rounding policy can be truthfully stated yet. Document the exact rule from Member 3's completed `DiscountProperties` and `DiscountService` here during integration; do not infer those values from seeded product prices.

## Order status lifecycle

Valid transitions:

- `PLACED` → `PAID`
- `PAID` → `SHIPPED`
- `PLACED` → `CANCELLED`
- `PAID` → `CANCELLED`

All other changes—including repeated cancellation and cancellation after shipment—return HTTP 409. Both cancellation routes share the same service logic. The order row lock ensures that concurrent lifecycle requests serialize; once the first cancellation commits `CANCELLED`, a subsequent request cannot restore stock again.

## Stock management rules

- Cancellation restores each order item's quantity to its associated product.
- When an order contains multiple items for one product, quantities are aggregated and the product is locked/restored once.
- Product locks are acquired in ascending product ID order to reduce deadlock risk.
- Missing products, invalid item quantities, or arithmetic overflow abort the transaction; status and stock changes roll back together.
- Cancellation does not modify order totals or historical unit prices.
- Order placement's stock deduction and rollback behavior is owned by the order-placement module and must be verified with its integration tests.

## Duplicate product handling

A product SKU is unique in the verified Product entity mapping. Within an order, repeated product lines are accepted by lifecycle restoration and summed per product. The order-placement module should decide whether it rejects or consolidates duplicate product requests; confirm and document that behavior from its implementation during integration.

## Seed data

`src/main/resources/data.sql` seeds active products with varied stock and one inactive product. This is limited to columns confirmed by the populated Product entity. Customer, Order, and OrderItem classes are package-only placeholders in the current workspace; adding guessed SQL for them risks a startup failure. Once those mappings are supplied, add representative customers and status-diverse orders, then reconcile each product's initial stock with non-cancelled order quantities and verify item prices/totals before enabling those inserts.

## Design assumptions and integration decisions

1. The lifecycle request body uses `{ "status": "PAID" }`.
2. `OrderRepository.findByIdForUpdate(Long)` locks the order row, and `ProductRepository.findByIdForUpdate(Long)` locks products.
3. The shared query mapper is exposed as `OrderQueryService.toResponse(Order)`; align this one call if Member 3 uses a different public method name.
4. Entity accessors used by the lifecycle service are `Order.getStatus()/setStatus()`, `Order.getItems()`, `OrderItem.getProduct()/getQuantity()`, and Product stock accessors.
5. The cancellation transaction owns both status mutation and stock restoration. No deletion/repricing occurs.
6. Customer/order SQL and non-lifecycle endpoint contracts remain pending the other members' actual mappings.

## Tests and coverage

Run focused lifecycle tests:

```powershell
.\mvnw.cmd -Dtest=OrderLifecycleServiceTest,OrderLifecycleControllerTest test
```

Run the project suite and JaCoCo verification:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean verify
```

JaCoCo output is written under `target/site/jacoco/`. At the time this README was written, the provided `pom.xml` coverage rule includes `ProductService` only; it does not enforce a 70% threshold for every service or for `OrderLifecycleService`. Have Member 1 update the approved shared JaCoCo rule if lifecycle service coverage is meant to be gated. Do not report a coverage percentage until the reports have actually been generated.

## Pipeline verification

Use the existing platform-provided pipeline for this repository; do not add a separate CI pipeline. Trigger it after the merged application compiles, inspect build/test/coverage/static-analysis results, and route findings to the owning member. No pipeline configuration or pipeline execution result is present in the current workspace, so pipeline status must be checked in the platform UI.

## Branch, commit, push, and pull request

Use the shared feature branch requested by the team. From the repository root:

```powershell
git switch feature/order-lifecycle
git status --short
git add README.md src/main/java/com/example/ordermanagement/service/OrderLifecycleService.java src/main/java/com/example/ordermanagement/controller/OrderLifecycleController.java src/main/java/com/example/ordermanagement/dto/OrderStatusUpdateRequest.java src/main/resources/data.sql src/test/java/com/example/ordermanagement/service/OrderLifecycleServiceTest.java src/test/java/com/example/ordermanagement/controller/OrderLifecycleControllerTest.java
git commit -m "Implement order lifecycle and cancellation"
git push -u origin feature/order-lifecycle
```

Open a pull request from `feature/order-lifecycle` to the team's agreed integration branch, describe the lifecycle behavior, include actual test/coverage results, and request review from the owners of the order, product, and exception modules. Resolve integration conflicts without overwriting files owned by other members.
