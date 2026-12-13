# REST API guide

Local base URL is [http://localhost:8080/api](http://localhost:8080/api/products). Explore the [Swagger UI](http://localhost:8080/swagger-ui/index.html) or import the [OpenAPI export](openapi.json) and [Postman collection](../postman/ShopSphere.postman_collection.json). The export describes 73 operations on 59 paths including image delivery. Swagger and OpenAPI generation are disabled under the production profile.

## Protocol

Use JSON and a cookie jar. Send `X-Shop: 1` on every POST, PUT and DELETE. Login returns HttpOnly cookies. No JWT is exposed in the JSON. On 401 try refreshing once, then sign in. Do not send secrets in URLs. Successful reads return an object, page or list. Successful writes can return an empty 200 or a created representation with 201. Errors carry an `error` message. Expect 400 for validation, 401 for authentication, 402 for a simulated decline, 403 for forbidden actions, 404 for unavailable or unowned records, 409 for conflicts, 413 for large files and 429 for rate limits.

## Endpoint map

Paths below start after `/api`. Braces identify path values. The OpenAPI file specifies request fields.

| Scope | Methods and paths | Purpose |
| --- | --- | --- |
| Public | POST auth/register, auth/login, auth/logout, auth/refresh, auth/forgot-password, auth/reset-password | Account and session lifecycle |
| Public | GET products, products/search, products/featured, products/trending, products/{id}, products/{id}/related | Browse, search and inspect products |
| Public | GET categories, categories/{id}, brands, offers | Navigation and eligible coupons |
| Public | GET products/{id}/reviews | Product ratings and comments |
| Public | POST quote, newsletter, assistant | Quote a guest basket, subscribe or query the assistant |
| Account | GET and PUT me, PUT me/password | Profile and credential change. The token field on me/password contains the current password. |
| Account | GET and PUT notifications, GET recent, POST recent/{id} | Alerts and browsing history |
| Account | GET and POST addresses, DELETE addresses/{id} | Delivery addresses |
| Account | GET and DELETE cart, POST cart/items and cart/merge, PUT and DELETE cart/items/{id} | Use cart line IDs for updates |
| Account | GET wishlist, POST wishlist/items, DELETE wishlist/items/{id} | Use product ID to remove |
| Account | POST products/{id}/reviews, GET reviews, PUT and DELETE reviews/{id} | One review per customer and product |
| Account | GET and POST orders, GET orders/{id}, POST orders/{id}/cancel | Order history, details and cancellation |
| Admin | GET admin/dashboard and admin/analytics | Optional from and to dates in YYYY-MM-DD |
| Admin | GET and POST admin/products, GET, PUT and DELETE admin/products/{id} | Search, create, edit or archive |
| Admin | POST admin/brands and admin/categories, PUT and DELETE each by ID | Public GET endpoints supply reference lists |
| Admin | POST admin/images | Multipart field file, JPEG or PNG, maximum 4 MB and 3000 pixels per side |
| Admin | GET admin/orders and admin/orders/{id}, PUT admin/orders/{id}/status | Filter by q, status or customer. Send status in uppercase. |
| Admin | GET admin/customers, PUT admin/customers/{id}?active=false | Search by q and change access |
| Admin | GET admin/inventory, GET admin/inventory/{id}, POST admin/inventory/adjust | Levels, movements and signed quantity changes |
| Admin | GET and POST admin/coupons, PUT admin/coupons/{id} | Coupon management |

## Product query

`GET /api/products?q=phone&category=4&max=20000&stock=1&sort=low&page=1&size=12`

Supported keys include q, category and brand IDs, min, max, rating, discount percentage, stock, featured, exclude, id, page and size. Omit stock or featured to disable that filter. Sort values are popular, low, high, rating or new. Default ranking prioritizes featured products then non-cancelled units. Results contain items, total, page and size. Page size is capped at 48.

## Checkout example

Add the following to `POST /api/cart/items`. Use an exact variant label for products with options.

```json
{"productId":11,"quantity":1,"variant":""}
```

Preview totals with `POST /api/quote`.

```json
{"items":[{"productId":11,"quantity":1,"variant":""}],"coupon":"WELCOME10","shipping":"STANDARD"}
```

Submit `POST /api/orders` using an ID from your own address list.

```json
{"addressId":1,"shipping":"STANDARD","method":"UPI","coupon":"WELCOME10","fail":false}
```

The server reads the authenticated cart again. A quote does not reserve inventory. Supported shipping methods are STANDARD and EXPRESS. Methods are COD, CARD and UPI. Setting fail to true on a card or UPI order exercises rollback. Never send financial credentials.

## Running the Postman flow

Import the collection, keep cookies enabled and set adminPassword locally in Postman. The collection generates a fresh customer and password, captures addressId and orderId, switches roles, confirms and cancels a demo order. Keep its variable values private. Use a disposable demo database with available product 11 and WELCOME10.
