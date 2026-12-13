# Final verification checklist

## Completed locally

- [x] Isolated MySQL 8 instance and separate integration schema
- [x] Java 21 clean Maven verify, 14 tests passed and executable JAR launched
- [x] Flyway migrations, repeat seed import and 27 SQL workbook examples
- [x] Generated demo customer and administrator credentials checked against the API
- [x] Registration, logout, login, catalogue search and authenticated wishlist
- [x] Mobile guest cart quantity and merge during registration
- [x] Coupon application, simulated decline, UPI success and cash-on-delivery concurrency
- [x] Order history, admin confirmation, customer tracking and cancellation
- [x] Inventory adjustment, image validation, product management and customer suspension
- [x] Dashboard metrics from SQL and Chart.js rendering
- [x] Local assistant retrieval and guest order privacy
- [x] Browser checks at four widths, plus mobile administration screens
- [x] OpenAPI export, Postman run and Compose configuration validation
- [x] Portfolio write-ups, screenshots, Mermaid diagrams and AWS deployment guide

## Outside local verification

- [ ] Start containers under Docker Desktop and execute hosted CI
- [ ] Verify SMTP delivery and an optional remote model using approved credentials
- [ ] Review demonstration policies and configure a real catalogue before publication
- [ ] Provision and test AWS only after explicit cost approval
- [ ] Perform load, accessibility, recovery and security reviews before a real launch
