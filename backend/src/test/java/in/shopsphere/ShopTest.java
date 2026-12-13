package in.shopsphere;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.*;
import in.shopsphere.repository.Store;
import in.shopsphere.service.impl.Identity;
import jakarta.servlet.http.Cookie;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest(
    properties = {
      "DB_NAME=shopsphere_test",
      "spring.datasource.url=jdbc:mysql://${DB_HOST:127.0.0.1}:${DB_PORT:3306}/shopsphere_test?sslMode=DISABLED&allowPublicKeyRetrieval=true",
      "ASSISTANT_KEY="
    })
@AutoConfigureMockMvc
class ShopTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired Store db;
  @Autowired Identity identity;

  @Value("${ADMIN_PASSWORD}")
  String adminPassword;

  String pass = "T3!a" + UUID.randomUUID();
  Cookie[] none = new Cookie[0];

  MvcResult send(String verb, String url, Object body, Cookie[] cookies, int code)
      throws Exception {
    var r =
        MockMvcRequestBuilders.request(HttpMethod.valueOf(verb), "/api/" + url)
            .header("X-Shop", "1");
    if (cookies.length > 0) r.cookie(cookies);
    if (body != null)
      r.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    return mvc.perform(r).andExpect(status().is(code)).andReturn();
  }

  JsonNode data(MvcResult r) throws Exception {
    return json.readTree(r.getResponse().getContentAsByteArray());
  }

  JsonNode get(String path, Cookie[] c) throws Exception {
    return data(send("GET", path, null, c, 200));
  }

  Cookie[] login(String email, String password) throws Exception {
    return send("POST", "auth/login", Map.of("email", email, "password", password), none, 200)
        .getResponse()
        .getCookies();
  }

  String register() throws Exception {
    String email = UUID.randomUUID() + "@example.test";
    send(
        "POST",
        "auth/register",
        Map.of("name", "Test", "email", email, "password", pass),
        none,
        201);
    return email;
  }

  Cookie[] buyer() throws Exception {
    return login(register(), pass);
  }

  Cookie[] admin() throws Exception {
    return login("admin@shopsphere.test", adminPassword);
  }

  Map<String, Object> line(long id, int qty) {
    return Map.of("productId", id, "quantity", qty);
  }

  long address(Cookie[] c) throws Exception {
    return data(send(
            "POST",
            "addresses",
            Map.of(
                "name",
                "Test",
                "phone",
                "0000000000",
                "street",
                "Lane",
                "state",
                "Karnataka",
                "city",
                "Mysuru",
                "pin",
                "570001"),
            c,
            200))
        .get("id")
        .asLong();
  }

  Map<String, Object> purchase(long address, String method, boolean fail) {
    return Map.of(
        "addressId",
        address,
        "method",
        method,
        "shipping",
        "STANDARD",
        "coupon",
        "WELCOME10",
        "fail",
        fail,
        "total",
        1);
  }

  long product(int stock) throws Exception {
    var b =
        Map.ofEntries(
            Map.entry("name", "Fixture"),
            Map.entry("description", "Test product"),
            Map.entry("specs", "Test"),
            Map.entry("category_id", 1),
            Map.entry("brand_id", 1),
            Map.entry("price", 1000),
            Map.entry("original", 1200),
            Map.entry("active", true),
            Map.entry("stock", stock),
            Map.entry("images", List.of("/assets/p1.webp")),
            Map.entry("variants", List.of()));
    return data(send("POST", "admin/products", b, admin(), 201)).get("id").asLong();
  }

  int stock(long id) throws Exception {
    return get("products/" + id, none).get("stock").asInt();
  }

  @Test
  void registrationLoginDuplicateAndRevocation() throws Exception {
    String email = register();
    var c = login(email, pass);
    assertTrue(c[0].isHttpOnly());
    assertEquals(email, get("me", c).get("email").asText());
    send(
        "POST",
        "auth/register",
        Map.of("email", email, "name", "Another", "password", pass),
        none,
        409);
    send("POST", "auth/login", Map.of("email", email, "password", pass + "x"), none, 401);
    var next = send("POST", "auth/refresh", null, c, 200).getResponse().getCookies();
    send("GET", "me", null, c, 401);
    send("POST", "auth/refresh", null, c, 401);
    send("POST", "auth/logout", null, next, 200);
    send("GET", "me", null, next, 401);
  }

  @Test
  void resetSingleUse() throws Exception {
    String email = register();
    var c = login(email, pass);
    String token = identity.recovery(email);
    var b = Map.of("token", token, "password", pass + "!");
    send("POST", "auth/reset-password", b, none, 200);
    send("POST", "auth/reset-password", b, none, 400);
    send("GET", "me", null, c, 401);
    login(email, pass + "!");
  }

  @Test
  void rejectsInvalidAndCrossOrigin() throws Exception {
    send(
        "POST", "auth/register", Map.of("name", "", "email", "bad", "password", "weak"), none, 400);
    mvc.perform(MockMvcRequestBuilders.post("/api/auth/logout")).andExpect(status().isForbidden());
    send("GET", "cart", null, none, 401);
  }

  @Test
  void catalogAndSearch() throws Exception {
    assertTrue(get("products", none).get("total").asInt() >= 104);
    assertEquals("Airwave Max Headphones", get("products/11", none).get("name").asText());
    var results =
        get("products/search?q=phone&category=4&max=20000&stock=true&sort=low", none).get("items");
    assertFalse(results.isEmpty());
    for (var p : results) assertTrue(p.get("price").asInt() <= 20000);
  }

  @Test
  void adminAndCustomerBoundary() throws Exception {
    var c = buyer();
    send("GET", "admin/dashboard", null, c, 403);
    send("DELETE", "admin/products/1", null, c, 403);
    send("GET", "orders/1", null, c, 404);
    send("POST", "orders/1/cancel", null, c, 404);
    send("POST", "orders", purchase(1, "CARD", false), c, 404);
    send("DELETE", "addresses/1", null, c, 200);
    assertEquals(1, db.count("select count(*) from addresses where id=1"));
    assertTrue(get("admin/dashboard", admin()).get("orders").asInt() >= 180);
  }

  @Test
  void guestMergeCartAndWishlist() throws Exception {
    var c = buyer();
    send("POST", "cart/items", line(1, 1), c, 200);
    send("POST", "cart/merge", Map.of("items", List.of(line(1, 2))), c, 200);
    var item = get("cart", c).get(0);
    assertEquals(3, item.get("quantity").asInt());
    String path = "cart/items/" + item.get("id");
    send("PUT", path, Map.of("quantity", 0), c, 400);
    send("PUT", path, Map.of("quantity", 2), c, 200);
    send("DELETE", path, null, c, 200);
    assertTrue(get("cart", c).isEmpty());
    for (int i = 0; i < 2; i++) send("POST", "wishlist/items", Map.of("productId", 1), c, 200);
    assertEquals(1, get("wishlist", c).size());
    send("DELETE", "wishlist/items/1", null, c, 200);
    assertTrue(get("wishlist", c).isEmpty());
  }

  @Test
  void couponLimits() throws Exception {
    for (String code : List.of("MISSING", "SAVE500"))
      send("POST", "quote", Map.of("items", List.of(line(6, 1)), "coupon", code), none, 400);
    var quote =
        data(
            send(
                "POST",
                "quote",
                Map.of("items", List.of(line(11, 1)), "coupon", "WELCOME10"),
                none,
                200));
    assertEquals(1000, quote.get("discount").asInt());
  }

  @Test
  void paymentPriceSnapshotAndCancellation() throws Exception {
    long id = product(2);
    var c = buyer();
    long a = address(c);
    send("POST", "cart/items", line(id, 3), c, 400);
    send("POST", "cart/items", line(id, 2), c, 200);
    send("POST", "orders", purchase(a, "CARD", true), c, 402);
    assertEquals(2, stock(id));
    assertFalse(get("cart", c).isEmpty());
    var order = data(send("POST", "orders", purchase(a, "CARD", false), c, 201));
    assertEquals(1890, order.get("total").asInt());
    assertEquals("SIMULATED_PAID", order.get("payment").asText());
    assertEquals(0, stock(id));
    String path = "orders/" + order.get("id");
    db.run("update products set price=900 where id=?", id);
    assertEquals(1000, get(path, c).at("/items/0/price").asInt());
    send("PUT", "admin/" + path + "/status", Map.of("status", "SHIPPED"), admin(), 400);
    send("POST", path + "/cancel", null, c, 200);
    assertEquals(2, stock(id));
    send("POST", path + "/cancel", null, c, 400);
    assertEquals(2, stock(id));
  }

  @Test
  void lastUnitUnderConcurrentCheckout() throws Exception {
    long id = product(1);
    var c1 = buyer();
    var c2 = buyer();
    long a = address(c1), b = address(c2);
    for (var c : List.of(c1, c2)) send("POST", "cart/items", line(id, 1), c, 200);
    var gate = new CyclicBarrier(2);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var results = new ArrayList<Future<Integer>>();
      for (int i = 0; i < 2; i++) {
        int n = i;
        results.add(
            pool.submit(
                () -> {
                  gate.await(5, TimeUnit.SECONDS);
                  return mvc.perform(
                          MockMvcRequestBuilders.post("/api/orders")
                              .cookie(n == 0 ? c1 : c2)
                              .header("X-Shop", "1")
                              .contentType(MediaType.APPLICATION_JSON)
                              .content(
                                  json.writeValueAsString(purchase(n == 0 ? a : b, "COD", false))))
                      .andReturn()
                      .getResponse()
                      .getStatus();
                }));
      }
      assertEquals(
          Set.of(201, 400),
          Set.of(
              results.get(0).get(10, TimeUnit.SECONDS), results.get(1).get(10, TimeUnit.SECONDS)));
    }
    assertEquals(0, stock(id));
    assertEquals(1, db.count("select count(*) from order_items where product_id=?", id));
  }

  @Test
  void managementLifecycle() throws Exception {
    var staff = admin();
    var c = buyer();
    long uid = get("me", c).get("id").asLong();
    send("PUT", "admin/customers/" + uid + "?active=false", null, staff, 200);
    send("GET", "me", null, c, 401);
    send("PUT", "admin/customers/" + uid + "?active=true", null, staff, 200);
    long id = product(3);
    String url = "admin/products/" + id;
    var data = (com.fasterxml.jackson.databind.node.ObjectNode) get(url, staff);
    data.put("price", 950);
    send("PUT", url, data, staff, 200);
    assertEquals(950, get("products/" + id, none).get("price").asInt());
    send(
        "POST",
        "admin/inventory/adjust",
        Map.of("productId", id, "delta", 2, "reason", "Restock"),
        staff,
        200);
    assertEquals(5, stock(id));
    assertEquals(2, get("admin/inventory/" + id, staff).size());
    send("DELETE", url, null, staff, 200);
    send("GET", "products/" + id, null, none, 404);
    assertFalse(get(url, staff).get("active").asBoolean());
    String name = "Demo " + UUID.randomUUID();
    send(
        "POST",
        "admin/categories",
        Map.of("name", name, "parent_id", 1, "image", "/assets/p1.webp"),
        staff,
        200);
    long cid = db.count("select id from categories where name=?", name);
    send("DELETE", "admin/categories/" + cid, null, staff, 200);
    String code = UUID.randomUUID().toString().substring(0, 8);
    send(
        "POST",
        "admin/coupons",
        Map.of(
            "kind",
            "FIXED",
            "code",
            code,
            "amount",
            20,
            "minimum",
            10,
            "cap",
            30,
            "expires",
            "2030-12-31",
            "max_uses",
            5,
            "active",
            true),
        staff,
        200);
    assertEquals(
        20,
        data(send("POST", "quote", Map.of("items", List.of(line(1, 1)), "coupon", code), none, 200))
            .get("discount")
            .asInt());
  }

  @Test
  void uploadValidation() throws Exception {
    var staff = admin();
    mvc.perform(
            MockMvcRequestBuilders.multipart("/api/admin/images")
                .file("file", new byte[] {1, 2, 3})
                .header("X-Shop", "1")
                .cookie(staff))
        .andExpect(status().isBadRequest());
    var png = new java.io.ByteArrayOutputStream();
    javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(8, 8, 1), "png", png);
    var r =
        mvc.perform(
                MockMvcRequestBuilders.multipart("/api/admin/images")
                    .file("file", png.toByteArray())
                    .header("X-Shop", "1")
                    .cookie(staff))
            .andExpect(status().isOk())
            .andReturn();
    String path = data(r).get("url").asText();
    assertTrue(path.startsWith("/uploads/"));
    mvc.perform(MockMvcRequestBuilders.get(path)).andExpect(status().isOk());
    java.nio.file.Files.delete(java.nio.file.Path.of("." + path));
  }

  @Test
  void assistantRetrievalAndPrivacy() throws Exception {
    var r =
        data(send("POST", "assistant", Map.of("message", "smartphones under ₹20,000"), none, 200));
    assertFalse(r.get("products").isEmpty());
    for (var p : r.get("products")) assertTrue(p.get("price").asInt() <= 20000);
    assertTrue(
        data(send("POST", "assistant", Map.of("message", "where is my order"), none, 200))
            .get("answer")
            .asText()
            .contains("Sign in"));
  }
}
