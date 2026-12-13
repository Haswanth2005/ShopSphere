# Java project write-up

I built the ShopSphere backend using Java 21 and Spring Boot. The main engineering problem was keeping the catalogue, shopping cart and inventory consistent when several customers shop at the same time. I separated HTTP request handling, business rules and database access so that each responsibility could be tested independently.

I used object-oriented design to encapsulate account data in a JPA entity and defined a Pricing interface for the basket service. Java records represent validated requests, price quotations and paginated results. An enum defines the permitted order transitions. Collections group quantities by product, while streams and lambda expressions sort checkout lines into a consistent locking order.

Spring MVC exposes REST APIs for authentication, product discovery, cart management, checkout and administration. Spring Security checks signed JWT cookies, active sessions and role assignments. BCrypt protects passwords. A central exception handler translates invalid input, missing records and database conflicts into HTTP responses that the frontend can display.

I integrated Spring Data JPA and Hibernate for account persistence and used parameterized JDBC queries for catalogue projections, inventory updates and dashboard aggregates. During checkout, a Spring transaction locks the cart and inventory records, recalculates discounts and tax using BigDecimal, stores historical unit prices and records stock movements. A failed payment simulation leaves the cart available for another attempt.

I verified the application with JUnit, Mockito, Spring Boot Test and a dedicated MySQL database. In one concurrency test, two customers attempted to buy the final unit. Exactly one order succeeded, and the inventory balance reached zero. A browser test also confirmed that an administrator’s order update appeared in the customer’s tracking view.
