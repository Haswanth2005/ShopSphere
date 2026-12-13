# ShopSphere requirements and traceability

The portfolio scenario uses INR and demonstration data. A visitor can discover products without registering. A customer owns addresses, reviews, a wishlist and orders. An administrator maintains the catalogue and fulfilment state. Payments never collect financial credentials.

| Requirement | Implementation | Evidence |
| --- | --- | --- |
| Search, sort, filter and paginate active products | Filters, Catalog, products.js | ShopTest catalogue case and Chrome search |
| Guest state and login | Identity, Gate, cart.js, auth.js | Merge, duplicate and session tests |
| Accurate quotes and stock | Basket, Orders, Catalog.adjust | Decline, price snapshot and last-unit tests |
| Customer ownership | Address and order queries include user ID | Boundary tests |
| Order processing | Status enum and OrderController | Browser confirmation and cancellation tests |
| Administration | AdminController, MerchandiseController, admin.js | Lifecycle tests and dashboard capture |
| Responsive UI | Shared CSS tokens and media queries | Four Chrome home captures |
| Optional assistant | Local catalogue retrieval and provider adapter | Budget and privacy tests, assistant capture |
| Operational packaging | Maven, Docker, Nginx, production properties | Local JAR, health response, Compose validation |

## Business rules

* Quantity ranges from 1 to 99 per line. A cart accepts at most 100 lines. Merge respects available stock, drops invalid options and limits incoming quantities. Similar items combine by product and option.
* Checkout accepts one active unexpired coupon subject to a global usage cap and minimum spend. Percentage discounts round half up to paise. Discounts cannot exceed the cap or subtotal.
* Standard shipping is ₹79 and free for subtotals over ₹999. Express costs ₹149. Demonstration tax is 5% of the discounted subtotal. No statutory tax compliance is implied.
* Pending → confirmed → processing → shipped → out for delivery → delivered. Customers or administrators may cancel through processing. Cancelled and delivered are terminal.
* Dashboard revenue and average order value use delivered orders, including tax and shipping, grouped by placement date. Category sales are merchandise amounts before discounts. Active inventory at five or fewer units is low. The catalogue popularity view counts non-cancelled units.
* Product deletion archives the listing. Referenced brands and categories are protected by foreign keys. Generated data is restricted to the demo migration. A new production database requires its own catalogue.

No uptime, throughput or public launch guarantee is made. See the [testing report](testing-report.md).
