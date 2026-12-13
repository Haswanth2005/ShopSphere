-- Flyway V1 / MySQL 8.0.19+
CREATE TABLE users (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  name varchar(80) NOT NULL,
  email varchar(180) NOT NULL UNIQUE,
  password varchar(100) NOT NULL,
  active boolean NOT NULL DEFAULT TRUE,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP,
  INDEX(created_at)
) ENGINE=InnoDB;

CREATE TABLE roles (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  name varchar(20) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE user_roles (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  role_id bigint NOT NULL,
  FOREIGN KEY (role_id) REFERENCES roles(id),
  UNIQUE(user_id,role_id)
) ENGINE=InnoDB;

CREATE TABLE categories (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  name varchar(80) NOT NULL UNIQUE,
  description varchar(1000),
  image varchar(500),
  parent_id bigint,
  FOREIGN KEY(parent_id) REFERENCES categories(id)
) ENGINE=InnoDB;

CREATE TABLE brands (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  name varchar(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE products (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  category_id bigint NOT NULL,
  FOREIGN KEY (category_id) REFERENCES categories(id),
  brand_id bigint NOT NULL,
  FOREIGN KEY (brand_id) REFERENCES brands(id),
  name varchar(140) NOT NULL,
  description text NOT NULL,
  specs varchar(1500) NOT NULL,
  price decimal(15,2) NOT NULL CHECK(price>0),
  original decimal(15,2) NOT NULL, CHECK(original>=price),
  active boolean NOT NULL DEFAULT TRUE,
  featured boolean NOT NULL DEFAULT FALSE,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP,
  INDEX(active,category_id,price),
  INDEX(name)
) ENGINE=InnoDB;

CREATE TABLE product_images (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  url varchar(500) NOT NULL,
  UNIQUE(product_id,url)
) ENGINE=InnoDB;

CREATE TABLE product_variants (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  label varchar(70) NOT NULL,
  UNIQUE(product_id,label)
) ENGINE=InnoDB;

CREATE TABLE inventory (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  quantity int NOT NULL CHECK(quantity>=0),
  UNIQUE(product_id)
) ENGINE=InnoDB;

CREATE TABLE inventory_transactions (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  delta int NOT NULL,
  reason varchar(150) NOT NULL,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP,
  INDEX(product_id,created_at)
) ENGINE=InnoDB;

CREATE TABLE carts (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  UNIQUE(user_id)
) ENGINE=InnoDB;

CREATE TABLE cart_items (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  cart_id bigint NOT NULL,
  FOREIGN KEY (cart_id) REFERENCES carts(id),
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  variant varchar(70) NOT NULL DEFAULT '',
  quantity int NOT NULL CHECK(quantity BETWEEN 1 AND 99),
  UNIQUE(cart_id,product_id,variant)
) ENGINE=InnoDB;

CREATE TABLE wishlists (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  UNIQUE(user_id)
) ENGINE=InnoDB;

CREATE TABLE wishlist_items (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  wishlist_id bigint NOT NULL,
  FOREIGN KEY (wishlist_id) REFERENCES wishlists(id),
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  UNIQUE(wishlist_id,product_id)
) ENGINE=InnoDB;

CREATE TABLE addresses (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  name varchar(80) NOT NULL,
  phone varchar(15) NOT NULL,
  street varchar(240) NOT NULL,
  city varchar(80) NOT NULL,
  state varchar(80) NOT NULL,
  pin varchar(6) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE coupons (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  code varchar(32) NOT NULL UNIQUE,
  kind varchar(12) NOT NULL CHECK(kind IN ('FIXED','PERCENT')),
  amount decimal(15,2) NOT NULL, CHECK(amount>0 AND (kind='FIXED' OR amount<=100)),
  minimum decimal(15,2) NOT NULL CHECK(minimum>=0),
  cap decimal(15,2) NOT NULL CHECK(cap>0),
  expires date NOT NULL,
  max_uses int NOT NULL CHECK(max_uses>0),
  active boolean NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE orders (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  address varchar(600) NOT NULL,
  shipping_method varchar(20) NOT NULL,
  status varchar(24) NOT NULL CHECK(status IN ('PENDING','CONFIRMED','PROCESSING','SHIPPED','OUT_FOR_DELIVERY','DELIVERED','CANCELLED')),
  subtotal decimal(15,2) NOT NULL,
  discount decimal(15,2) NOT NULL,
  shipping decimal(15,2) NOT NULL,
  tax decimal(15,2) NOT NULL,
  total decimal(15,2) NOT NULL CHECK(total>=0),
  created_at timestamp DEFAULT CURRENT_TIMESTAMP,
  INDEX(user_id,created_at),
  INDEX(status,created_at),
  INDEX(created_at)
) ENGINE=InnoDB;

CREATE TABLE order_items (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  order_id bigint NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(id),
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  name varchar(140) NOT NULL,
  variant varchar(70) NOT NULL DEFAULT '',
  quantity int NOT NULL CHECK(quantity>0),
  price decimal(15,2) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE payments (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  order_id bigint NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(id),
  method varchar(20) NOT NULL,
  status varchar(20) NOT NULL,
  amount decimal(15,2) NOT NULL,
  UNIQUE(order_id)
) ENGINE=InnoDB;

CREATE TABLE reviews (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  rating int NOT NULL CHECK(rating BETWEEN 1 AND 5),
  body varchar(1500) NOT NULL,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(product_id,user_id)
) ENGINE=InnoDB;

CREATE TABLE coupon_usage (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  coupon_id bigint NOT NULL,
  FOREIGN KEY (coupon_id) REFERENCES coupons(id),
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  order_id bigint NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(id),
  UNIQUE(order_id)
) ENGINE=InnoDB;

CREATE TABLE refresh_tokens (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  digest char(64) NOT NULL UNIQUE,
  expires timestamp NOT NULL
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  digest char(64) NOT NULL UNIQUE,
  expires timestamp NOT NULL
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  message varchar(240) NOT NULL,
  seen boolean DEFAULT FALSE,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE recently_viewed_products (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  user_id bigint NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  product_id bigint NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products(id),
  viewed_at timestamp DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id,product_id)
) ENGINE=InnoDB;

CREATE TABLE newsletter_subscribers (
  id bigint PRIMARY KEY AUTO_INCREMENT,
  email varchar(180) NOT NULL UNIQUE,
  created_at timestamp DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

INSERT INTO roles(id,name) VALUES(1,'CUSTOMER'),(2,'ADMIN');
CREATE VIEW product_stats AS
SELECT p.id, COALESCE(r.rating,0) rating, COALESCE(r.reviews,0) reviews, COALESCE(s.sold,0) sold
FROM products p
LEFT JOIN (SELECT product_id,ROUND(AVG(rating),1) rating,COUNT(*) reviews FROM reviews GROUP BY product_id) r ON r.product_id=p.id
LEFT JOIN (SELECT product_id,SUM(quantity) sold FROM order_items i INNER JOIN orders o ON o.id=i.order_id WHERE o.status<>'CANCELLED' GROUP BY product_id) s ON s.product_id=p.id;
