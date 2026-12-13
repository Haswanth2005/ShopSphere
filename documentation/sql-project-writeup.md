# SQL project write-up

I designed a MySQL 8 database for ShopSphere around the relationship between a product, a customer and a purchase. The schema contains 26 application tables. Categories, brands, images, variants and inventory have separate responsibilities. Junction tables connect accounts to roles and products to wishlists. A self-referencing foreign key supports subcategories.

Normalization reduces duplication in the live catalogue. An order deliberately retains the delivery address, product name, selected option and unit price at purchase. This preserves the buyer’s record even when the store changes a price or a customer removes an address. I verified that changing the catalogue price did not alter an existing order line.

I used primary and foreign keys, unique constraints and check constraints to prevent invalid relationships, duplicate email addresses, duplicate wishlist entries and negative stock. For catalogue queries, a view aggregates ratings and sales separately before joining products. This avoids counting the same sale repeatedly when a product has several reviews.

The reporting workbook uses inner joins to connect orders and products, left joins to include customers without orders, grouped aggregates for revenue and HAVING for repeat buyers. Correlated subqueries compare prices with category averages. Common table expressions and window functions calculate monthly registration changes, sales rankings and running revenue.

I added indexes for frequent lookups by customer, order status, category and placement date. Checkout uses row locks, conditional updates and a transaction to coordinate changes across inventory, payments and orders. I ran the SQL workbook on MySQL and replayed the demo seed in a scratch schema to check duplicate prevention. A concurrent checkout test confirmed that the final unit could only be sold once.
