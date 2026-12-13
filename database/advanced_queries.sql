-- ShopSphere analytical workbook for MySQL 8. Gross merchandise excludes tax and shipping.
-- 01 Top ten delivered products by units
SELECT i.product_id, p.name, SUM(i.quantity) AS units
FROM order_items i INNER JOIN products p ON p.id=i.product_id
JOIN orders o ON o.id=i.order_id WHERE o.status='DELIVERED'
GROUP BY i.product_id,p.name ORDER BY units DESC LIMIT 10;

-- 02 Delivered order revenue by placement month
SELECT DATE_FORMAT(created_at,'%Y-%m') AS month_key, SUM(total) revenue
FROM orders WHERE status='DELIVERED' GROUP BY month_key ORDER BY month_key;

-- 03 Category merchandise sales before coupons
SELECT c.name, SUM(i.quantity*i.price) gross FROM order_items i
JOIN orders o ON o.id=i.order_id JOIN products p ON p.id=i.product_id
JOIN categories c ON c.id=p.category_id WHERE o.status='DELIVERED'
GROUP BY c.id ORDER BY gross DESC;

-- 04 Highest spending customers
SELECT u.id,u.name,SUM(o.total) spend FROM users u JOIN orders o ON o.user_id=u.id
WHERE o.status='DELIVERED' GROUP BY u.id ORDER BY spend DESC LIMIT 10;

-- 05 Products to reorder
SELECT p.name,i.quantity FROM inventory i JOIN products p ON p.id=i.product_id
WHERE p.active AND i.quantity<=5 ORDER BY i.quantity;

-- 06 Registered buyers with no order
SELECT u.id,u.name FROM users u JOIN user_roles ur ON ur.user_id=u.id
LEFT JOIN orders o ON o.user_id=u.id WHERE ur.role_id=1 AND o.id IS NULL;

-- 07 Average delivered order value by delivery option
SELECT shipping_method,ROUND(AVG(total),2) aov FROM orders
WHERE status='DELIVERED' GROUP BY shipping_method;

-- 08 Most wishlisted departments
SELECT c.name,COUNT(DISTINCT w.wishlist_id) shoppers FROM categories c
JOIN products p ON p.category_id=c.id JOIN wishlist_items w ON w.product_id=p.id
GROUP BY c.id ORDER BY shoppers DESC;

-- 09 Unit ranking within each category including ties
SELECT p.name,p.category_id,s.sold,
DENSE_RANK() OVER(PARTITION BY p.category_id ORDER BY s.sold DESC) sales_rank
FROM products p JOIN product_stats s ON s.id=p.id;

-- 10 Coupon utilization including unused codes
SELECT c.code,COUNT(x.id) uses_count,ROUND(100*COUNT(x.id)/c.max_uses,2) pct,
COALESCE(SUM(o.discount),0) cost FROM coupons c LEFT JOIN coupon_usage x ON x.coupon_id=c.id
LEFT JOIN orders o ON o.id=x.order_id GROUP BY c.id;

-- 11 Monthly registration growth over previous active month
WITH signups AS (SELECT DATE_FORMAT(created_at,'%Y-%m') m,COUNT(*) n
FROM users JOIN user_roles r ON users.id=r.user_id WHERE role_id=1 GROUP BY m)
SELECT m,n,n-LAG(n) OVER(ORDER BY m) growth FROM signups;

-- 12 Monthly cancellation percentage
SELECT DATE_FORMAT(created_at,'%Y-%m') m,ROUND(100*AVG(status='CANCELLED'),2) pct
FROM orders GROUP BY m ORDER BY m;

-- 13 Active listings priced above their category average
SELECT p.name,p.price FROM products p WHERE p.active AND p.price>
(SELECT AVG(p2.price) FROM products p2 WHERE p2.category_id=p.category_id AND p2.active);

-- 14 Products with at least five reviews and strong satisfaction
SELECT product_id,COUNT(*) responses,AVG(rating) stars FROM reviews
GROUP BY product_id HAVING COUNT(*)>=5 AND AVG(rating)>=4.4 ORDER BY stars DESC;

-- 15 Repeat buyers with at least two deliveries
SELECT user_id,COUNT(*) deliveries FROM orders WHERE status='DELIVERED'
GROUP BY user_id HAVING COUNT(*)>=2 ORDER BY deliveries DESC;

-- 16 Orders where payments do not reconcile
SELECT o.id,o.total,p.amount FROM orders o LEFT JOIN payments p ON p.order_id=o.id
WHERE p.id IS NULL OR p.amount<>o.total;

-- 17 Inventory ledger discrepancies
SELECT i.product_id,i.quantity,COALESCE(SUM(t.delta),0) ledger
FROM inventory i LEFT JOIN inventory_transactions t ON t.product_id=i.product_id
GROUP BY i.product_id,i.quantity HAVING i.quantity<>ledger;

-- 18 Running delivered revenue by order date
WITH daily AS (SELECT DATE(created_at) d,SUM(total) amount FROM orders
WHERE status='DELIVERED' GROUP BY d)
SELECT d,amount,SUM(amount) OVER(ORDER BY d) cumulative FROM daily;

-- 19 Pending orders older than two days
SELECT id,created_at,TIMESTAMPDIFF(HOUR,created_at,NOW()) age_hours FROM orders
WHERE status='PENDING' AND created_at<NOW()-INTERVAL 2 DAY ORDER BY created_at;

-- 20 Value of open carts using current prices
SELECT c.user_id,SUM(p.price*l.quantity) cart_value FROM carts c
JOIN cart_items l ON l.cart_id=c.id JOIN products p ON p.id=l.product_id
WHERE p.active GROUP BY c.user_id ORDER BY cart_value DESC;

-- 21 Customers interested in unavailable products
SELECT w.product_id,COUNT(*) interested FROM wishlist_items w
JOIN inventory i ON i.product_id=w.product_id WHERE i.quantity=0 GROUP BY w.product_id;

-- 22 Days between purchases by customer
WITH history AS (SELECT user_id,id,created_at,LAG(created_at)
OVER(PARTITION BY user_id ORDER BY created_at,id) prior_date FROM orders WHERE status='DELIVERED')
SELECT user_id,id,DATEDIFF(created_at,prior_date) gap_days FROM history WHERE prior_date IS NOT NULL;

-- 23 Latest movement per SKU
WITH movements AS (SELECT t.*,ROW_NUMBER() OVER(PARTITION BY product_id ORDER BY id DESC) rn
FROM inventory_transactions t) SELECT product_id,delta,reason,created_at FROM movements WHERE rn=1;

-- 24 Average markdown by brand
SELECT b.name,ROUND(100*AVG(1-p.price/p.original),1) avg_pct FROM products p
JOIN brands b ON b.id=p.brand_id WHERE p.active GROUP BY b.id ORDER BY avg_pct DESC;

-- 25 Payment method mix excluding cancellations
SELECT method,COUNT(*) payments,SUM(amount) value_inr FROM payments
WHERE status<>'VOID' GROUP BY method;

-- 26 Recently viewed products still absent from the viewer's wishlist
SELECT v.user_id,v.product_id FROM recently_viewed_products v
WHERE v.viewed_at>=NOW()-INTERVAL 7 DAY AND NOT EXISTS
(SELECT 1 FROM wishlists w JOIN wishlist_items l ON w.id=l.wishlist_id
WHERE w.user_id=v.user_id AND l.product_id=v.product_id);

-- 27 Rehearse subscriber maintenance without persisting changes
START TRANSACTION;
INSERT INTO newsletter_subscribers(email) VALUES(CONCAT(UUID(),'@example.invalid'));
SET @subscriber=LAST_INSERT_ID();
UPDATE newsletter_subscribers SET email=CONCAT(UUID(),'@example.invalid') WHERE id=@subscriber;
DELETE FROM newsletter_subscribers WHERE id=@subscriber;
ROLLBACK;
