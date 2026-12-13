-- Demonstration data only. For a dedicated demo DB. Never import into production.
INSERT IGNORE INTO categories (id,name,image,description) VALUES
(1,'Electronics','/assets/p1.webp','Explore our electronics collection.'),
(2,'Fashion','/assets/p2.webp','Explore our fashion collection.'),
(3,'Footwear','/assets/p3.webp','Explore our footwear collection.'),
(4,'Smartphones','/assets/p4.webp','Explore our smartphones collection.'),
(5,'Home and Living','/assets/p5.webp','Explore our home and living collection.'),
(6,'Beauty and Personal Care','/assets/p6.webp','Explore our beauty and personal care collection.'),
(7,'Sports and Fitness','/assets/p7.webp','Explore our sports and fitness collection.'),
(8,'Gaming','/assets/p8.webp','Explore our gaming collection.'),
(9,'Laptops','/assets/p9.webp','Explore our laptops collection.'),
(10,'Accessories','/assets/p10.webp','Explore our accessories collection.');

INSERT IGNORE INTO brands (id,name) VALUES
(1,'Sonic'),
(2,'Loom'),
(3,'Stride'),
(4,'Nova'),
(5,'Forma'),
(6,'Bloom'),
(7,'Pace'),
(8,'Arcade'),
(9,'Byte'),
(10,'Caravan'),
(11,'Aural'),
(12,'Pulse'),
(13,'Urban'),
(14,'Terrain'),
(15,'Aura'),
(16,'Nimbus'),
(17,'Pixelcraft'),
(18,'Clay');

INSERT IGNORE INTO users (id,name,email,password,created_at) VALUES
(1,'Aanya Rao','customer@shopsphere.test','!',date_sub(now(),interval 390 day)),
(2,'Rohan Shah','rohan@shopsphere.test','!',date_sub(now(),interval 372 day)),
(3,'Neha Sen','neha@shopsphere.test','!',date_sub(now(),interval 354 day)),
(4,'Aryan Patel','aryan@shopsphere.test','!',date_sub(now(),interval 336 day)),
(5,'Isha Nair','isha@shopsphere.test','!',date_sub(now(),interval 318 day)),
(6,'Arjun Rao','arjun@shopsphere.test','!',date_sub(now(),interval 300 day)),
(7,'Dev Shah','dev@shopsphere.test','!',date_sub(now(),interval 282 day)),
(8,'Diya Sen','diya@shopsphere.test','!',date_sub(now(),interval 264 day)),
(9,'Riya Patel','riya@shopsphere.test','!',date_sub(now(),interval 246 day)),
(10,'Raj Nair','raj@shopsphere.test','!',date_sub(now(),interval 228 day)),
(11,'Avni Rao','avni@shopsphere.test','!',date_sub(now(),interval 210 day)),
(12,'Tara Shah','tara@shopsphere.test','!',date_sub(now(),interval 192 day)),
(13,'Sid Sen','sid@shopsphere.test','!',date_sub(now(),interval 174 day)),
(14,'Manav Patel','manav@shopsphere.test','!',date_sub(now(),interval 156 day)),
(15,'Kabir Nair','kabir@shopsphere.test','!',date_sub(now(),interval 138 day)),
(16,'Anjali Rao','anjali@shopsphere.test','!',date_sub(now(),interval 120 day)),
(17,'Vaibhav Shah','vaibhav@shopsphere.test','!',date_sub(now(),interval 102 day)),
(18,'Naina Sen','naina@shopsphere.test','!',date_sub(now(),interval 84 day)),
(19,'Mira Patel','mira@shopsphere.test','!',date_sub(now(),interval 66 day)),
(20,'Amar Nair','amar@shopsphere.test','!',date_sub(now(),interval 48 day));

INSERT IGNORE INTO carts (id,user_id) VALUES
(1,1),
(2,2),
(3,3),
(4,4),
(5,5),
(6,6),
(7,7),
(8,8),
(9,9),
(10,10),
(11,11),
(12,12),
(13,13),
(14,14),
(15,15),
(16,16),
(17,17),
(18,18),
(19,19),
(20,20);

INSERT IGNORE INTO wishlists (id,user_id) VALUES
(1,1),
(2,2),
(3,3),
(4,4),
(5,5),
(6,6),
(7,7),
(8,8),
(9,9),
(10,10),
(11,11),
(12,12),
(13,13),
(14,14),
(15,15),
(16,16),
(17,17),
(18,18),
(19,19),
(20,20);

INSERT IGNORE INTO user_roles (id,user_id,role_id) VALUES
(1,1,1),
(2,2,1),
(3,3,1),
(4,4,1),
(5,5,1),
(6,6,1),
(7,7,1),
(8,8,1),
(9,9,1),
(10,10,1),
(11,11,1),
(12,12,1),
(13,13,1),
(14,14,1),
(15,15,1),
(16,16,1),
(17,17,1),
(18,18,1),
(19,19,1),
(20,20,1);

INSERT IGNORE INTO addresses (id,user_id,name,phone,street,city,state,pin) VALUES
(1,1,'Aanya Rao','0000000000','27 Demo Lane','Bengaluru','Karnataka','560001');

INSERT IGNORE INTO coupons (id,code,kind,amount,minimum,cap,expires,max_uses) VALUES
(1,'WELCOME10','PERCENT',10,499,1000,'2030-12-31',500),
(2,'SAVE500','FIXED',500,3999,500,'2030-12-31',100);

CREATE TEMPORARY TABLE demo_models(id int,category int,name varchar(140),price int,specs varchar(255));
INSERT IGNORE INTO demo_models (id,category,name,price,specs) VALUES
(1,1,'Studio Wireless Headphones',5999,'40 mm drivers, Bluetooth 5.3, 35 hours'),
(2,2,'Classic Denim Jacket',1899,'Cotton denim, relaxed fit'),
(3,3,'Court Retro Sneakers',2999,'Suede and mesh, rubber outsole'),
(4,4,'Coral 5G Smartphone',17999,'128 GB, OLED, 50 MP'),
(5,5,'Walnut Lounge Chair',12999,'Solid wood, cushioned seat'),
(6,6,'Dew Drop Facial Serum',849,'30 ml, rose water'),
(7,7,'Street Basketball',1299,'Size 7, indoor and outdoor'),
(8,8,'Dual Wireless Controller',3999,'Bluetooth, rechargeable battery'),
(9,9,'Air 14 Laptop',54999,'16 GB RAM, 512 GB SSD, programming'),
(10,10,'Saddle Crossbody Bag',2399,'Vegan leather, magnetic clasp'),
(11,1,'Airwave Max Headphones',18999,'Active noise cancellation, spatial audio, 30 hours'),
(12,1,'Active Smartwatch',4499,'AMOLED, 7-day battery'),
(13,1,'Mini Bluetooth Speaker',1999,'12 W, splash resistant'),
(14,2,'Forest Crew Sweatshirt',1499,'Organic cotton fleece'),
(15,3,'Court White Sneakers',2699,'Lace-up, recycled upper'),
(16,4,'Titanium Pro Smartphone',65999,'256 GB, 120 Hz, 48 MP'),
(17,1,'Mirrorless Camera',49999,'24 MP, 4K, interchangeable lens'),
(18,2,'Aviator Bomber Jacket',2499,'Recycled nylon, zip closure'),
(19,3,'Coral Running Shoes',3399,'Breathable knit, foam midsole'),
(20,4,'Sapphire 5G Smartphone',14999,'128 GB, 5000 mAh, dual SIM'),
(21,5,'Mushroom Table Lamp',1799,'Dimmable LED, 8 W'),
(22,6,'Amber Eau de Parfum',1799,'50 ml, warm floral'),
(23,7,'Studio Yoga Mat',899,'6 mm, non-slip surface'),
(24,8,'RGB Gaming Headphones',2599,'USB, boom mic, surround sound'),
(25,9,'Forge 15 Laptop',74999,'32 GB RAM, 1 TB SSD, gaming and programming'),
(26,10,'Coast Sunglasses',1699,'Polarised lenses, black acetate'),
(27,1,'Olive Wireless Earbuds',2299,'Bluetooth, touch control, charging case'),
(28,10,'Trail Backpack',2099,'24 litres, laptop sleeve'),
(29,5,'Oak Desk Clock',999,'Quiet quartz movement'),
(30,6,'Cloud Face Cream',649,'50 ml, light gel texture'),
(31,7,'Grip Dumbbell Pair',1199,'2 kg each, neoprene'),
(32,8,'RGB Gaming Keyboard',3299,'Mechanical switches, USB-C');

INSERT IGNORE INTO products(id,category_id,brand_id,name,description,specs,price,original,featured)
SELECT id,category,brand,title,concat(title,' — ',elt(category,'Bring your favourite music and media along.','An easy layer for everyday wear.','Designed for long days on your feet.','Capture the everyday and stay connected.','A considered accent for your living space.','A little luxury for your daily routine.','Built for regular training.','Upgrade your gaming setup.','A portable workspace for study and development.','An everyday companion for the city.'),' Features include ',specs,'.'),specs,cost,round(cost/(1-elt(mod(id,5)+1,.15,.2,.3,.35,.4)),-2)-1,id in (1,3,6,12)
FROM (select m.id+32*k id,category,mod(m.id+3*k-1,18)+1 brand,concat(name,elt(k+1,'',' Plus',' Pro II',' SE')) title,specs,price+100*k*(1+floor(price/1000)) cost
from demo_models m cross join (select 0 k union all select 1 union all select 2 union all select 3) series) models where id<=104 order by id;

DROP TEMPORARY TABLE demo_models;
INSERT IGNORE INTO product_images(id,product_id,url)
select id,id,concat('/assets/p',1+mod(id-1,32),'.webp') from products where id<=104;
INSERT IGNORE INTO product_images(id,product_id,url) values (105,11,'/assets/hero0.webp'),(106,3,'/assets/hero3.webp');
INSERT IGNORE INTO product_variants(product_id,label)
select id,if(category_id=2,elt(n,'S','M','L','XL'),concat('UK ',n+5)) from products cross join (select 1 n union all select 2 union all select 3 union all select 4) sizes where category_id in (2,3) and id<=104;
INSERT IGNORE INTO inventory(product_id,quantity)
select id,case when mod(id,13)=0 then 0 when mod(id,9)=0 then 4 else 15+mod(id,28) end from products where id<=104;
INSERT IGNORE INTO inventory_transactions(id,product_id,delta,reason)
select product_id,product_id,quantity,'Opening balance after demo sales' from inventory where product_id<=104;

INSERT IGNORE INTO reviews(product_id,user_id,rating,body)
select p.id,u.id,elt(1+mod(u.id+p.id,7),5,4,5,5,4,3,5),
elt(1+mod(u.id+2*p.id,7),'Arrived on time and feels well made.','Just as described. The finish is lovely.','Good value at the sale price.','The colour matches the pictures.','Easy to order and nicely packed.','Would have liked simpler packaging.','Happy with the quality after a month.')
from products p cross join users u where p.id<=104 and u.id between 2 and 6+mod(p.id,9);

CREATE TEMPORARY TABLE demo_sales AS
WITH RECURSIVE seq AS (SELECT 0 n UNION ALL SELECT n+1 FROM seq WHERE n<179)
SELECT 180-n id,1+mod(n*7,greatest(1,least(20,floor((390-floor(n*n/93))/18)))) customer,
p.id product,p.name,p.price,if(p.category_id=2,'M',if(p.category_id=3,'UK 7','')) variant,
1+(mod(n,6)=0) qty,p.price*(1+(mod(n,6)=0)) subtotal,
case when mod(n,17)=5 then 'CANCELLED' when n<13 then elt(1+mod(n,5),'PENDING','CONFIRMED','PROCESSING','SHIPPED','OUT_FOR_DELIVERY') else 'DELIVERED' end state,
date_sub(now(),interval floor(n*n/93) day) placed
FROM seq join products p on p.id=if(mod(n,7)=0,elt(1+mod(n,4),1,3,6,12),1+mod(n*37,104));
INSERT IGNORE INTO orders(id,user_id,address,shipping_method,status,subtotal,discount,shipping,tax,total,created_at)
select id,customer,'Demo Lane, Bengaluru, Karnataka 560001','STANDARD',state,subtotal,0,if(subtotal>999,0,79),round(subtotal*.05,2),round(subtotal*1.05,2)+if(subtotal>999,0,79),placed from demo_sales order by id;
INSERT IGNORE INTO order_items(id,order_id,product_id,name,variant,quantity,price)
select id,id,product,name,variant,qty,price from demo_sales;
INSERT IGNORE INTO payments(order_id,method,status,amount)
select id,if(mod(id,2),'UPI','CARD'),if(status='CANCELLED','VOID','SIMULATED_PAID'),total from orders where id<=180;
DROP TEMPORARY TABLE demo_sales;
