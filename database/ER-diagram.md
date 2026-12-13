# ShopSphere entities

```mermaid
erDiagram
  users ||--o{ user_roles : "user_id"
  roles ||--o{ user_roles : "role_id"
  categories ||--o{ products : "category_id"
  brands ||--o{ products : "brand_id"
  products ||--o{ product_images : "product_id"
  products ||--o{ product_variants : "product_id"
  products ||--|| inventory : "product_id"
  products ||--o{ inventory_transactions : "product_id"
  users ||--|| carts : "user_id"
  carts ||--o{ cart_items : "cart_id"
  products ||--o{ cart_items : "product_id"
  users ||--|| wishlists : "user_id"
  wishlists ||--o{ wishlist_items : "wishlist_id"
  products ||--o{ wishlist_items : "product_id"
  users ||--o{ addresses : "user_id"
  users ||--o{ orders : "user_id"
  orders ||--o{ order_items : "order_id"
  products ||--o{ order_items : "product_id"
  orders ||--|| payments : "order_id"
  products ||--o{ reviews : "product_id"
  users ||--o{ reviews : "user_id"
  coupons ||--o{ coupon_usage : "coupon_id"
  users ||--o{ coupon_usage : "user_id"
  orders ||--o| coupon_usage : "order_id"
  users ||--o{ refresh_tokens : "user_id"
  users ||--o{ password_reset_tokens : "user_id"
  users ||--o{ notifications : "user_id"
  users ||--o{ recently_viewed_products : "user_id"
  products ||--o{ recently_viewed_products : "product_id"
  categories o|--o{ categories : parent_id
  newsletter_subscribers { varchar email UK }
```

Standalone subscriptions need no account. Inventory, cart, wishlist and payment each have a unique owner. Order line names, selections, prices and delivery addresses are historical snapshots.
