# Verification report

Local run on 13 December 2026. These are development results. No cloud or live payment tests were performed.

| Check | Observed result |
| --- | --- |
| Java 21.0.13, Maven 3.9.11, Spring Boot 3.5.8 | Clean verify and executable JAR build succeeded |
| JUnit 5, Mockito, Spring Boot Test, MockMvc | 14 passed, 0 failed, 0 errors, 0 skipped |
| MySQL 8.0.46, Flyway | Both migrations applied to new databases. A scratch import of the schema and two seed runs left 104 products and 180 orders. |
| SQL workbook | MySQL executed all 27 numbered examples with exit code 0 |
| Browser | Playwright Core with installed Chrome, exit code 0 on packaged JAR |
| Postman via Newman | 21 requests, 23 assertions, 0 failures |
| Runtime | Actuator health UP. Swagger export contains 73 operations. Both generated local logins returned their expected role. |
| Docker Compose | Configuration parsed with docker compose config -q. Docker Desktop engine unavailable. No container run. |

## Automated cases

The two rule tests cover terminal states and prevention of phantom ledger entries after a failed adjustment. Twelve integration tests run against a separate MySQL schema. They cover registration, duplicate handling, login, refresh rotation, logout, reset token reuse, missing CSRF headers, invalid input, catalogue search, ownership, guest cart merge, wishlist uniqueness, coupons, price snapshots, payment failure, cancellation, concurrency, management operations, upload validation, assistant retrieval and privacy.

The last-unit test creates two users with separate carts, synchronizes checkout with a barrier and asserts one 201 and one 400, zero remaining stock and exactly one order line. This is a focused race test, not a load test.

The [Chrome scenario](../tests/store.cjs) opens the local storefront, checks horizontal fit at 375, 768, 1024 and 1440 pixels, searches the assistant, registers, signs out and signs in, searches headphones, saves an item, adds it to the cart and applies WELCOME10. It creates a delivery address, chooses simulated UPI, places an order and opens order history. A second isolated browser context signs in as administrator and confirms the order. The customer refreshes and sees the updated tracking step. The scenario checks mobile customer routes and opens all six administration management tables. The separate [mobile scenario](../tests/mobile.cjs) verified a two-unit guest merge through registration, category and price filters, list layout and a 375-pixel page width on the dashboard, products, orders and inventory. Captures come from the local app and contain demonstration data.

## Reproduction and limits

Use the [README instructions](../README.md). Run the Maven suite against shopsphere_test. Browser and Postman runs create records in the running demo store. Repeated browser runs consume stock. Maven creates fixtures with fresh IDs and does not reset the schema. Use a new disposable schema for a clean baseline.

The SMTP transport, live language model, AWS resources, container image, hosted workflow and Nginx certificate installation were not exercised. No independent penetration test, accessibility audit, cross-browser certification, taxation review or production load campaign was performed. Mockito reports a dynamic agent warning under the tested JDK.
