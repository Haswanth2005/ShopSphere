package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Cart.*;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@lombok.RequiredArgsConstructor
public class CartController {
  private final Store db;
  private final Basket basket;

  @GetMapping("/cart")
  public List<Row> cart() {
    return basket.list();
  }

  @PostMapping("/cart/items")
  public void add(@RequestBody @Valid Item item) {
    basket.add(List.of(item), false);
  }

  @PostMapping("/cart/merge")
  public void merge(@RequestBody @Valid Request b) {
    basket.add(b.items(), true);
  }

  public record Quantity(@Min(1) @Max(99) int quantity) {}

  @PutMapping("/cart/items/{id}")
  @Transactional
  public void quantity(@PathVariable long id, @RequestBody @Valid Quantity b) {
    check(
        db.run(
                "update cart_items set quantity=? where id=? and cart_id=?",
                b.quantity,
                id,
                basket.cart(true))
            == 1,
        "Cart item missing.");
    basket.calculate(basket.saved(), null, null, false);
  }

  @DeleteMapping("/cart/items/{id}")
  @Transactional
  public void remove(@PathVariable long id) {
    db.run("delete from cart_items where id=? and cart_id=?", id, basket.cart(true));
  }

  @DeleteMapping("/cart")
  @Transactional
  public void clear() {
    db.run("delete from cart_items where cart_id=?", basket.cart(true));
  }

  @PostMapping("/quote")
  public Quote quote(@RequestBody @Valid Request b) {
    return basket.calculate(b.items(), b.coupon(), b.shipping(), false);
  }

  @GetMapping("/wishlist")
  public List<Row> wish() {
    return db.rows(
        Catalog.FIELDS
            + Catalog.FROM
            + " join wishlist_items wi on p.id=wi.product_id join wishlists w on"
            + " w.id=wi.wishlist_id where w.user_id=? order by wi.id desc",
        user());
  }

  public record Wish(@Positive long productId) {}

  @PostMapping("/wishlist/items")
  public void wish(@RequestBody @Valid Wish b) {
    db.run(
        "insert into wishlist_items(wishlist_id,product_id) select w.id,p.id from wishlists w join"
            + " products p on p.id=? and p.active where w.user_id=? on duplicate key update"
            + " product_id=p.id",
        b.productId,
        user());
  }

  @DeleteMapping("/wishlist/items/{id}")
  public void unwish(@PathVariable long id) {
    db.run(
        "delete from wishlist_items where product_id=? and wishlist_id=(select id from wishlists"
            + " where user_id=?)",
        id,
        user());
  }

  public record Address(
      @NotBlank @Size(max = 80) String name,
      @NotBlank @Pattern(regexp = "[0-9]{10}") String phone,
      @NotBlank @Size(max = 240) String street,
      @NotBlank @Size(max = 80) String city,
      @NotBlank @Size(max = 80) String state,
      @NotBlank @Pattern(regexp = "[0-9]{6}") String pin) {}

  @GetMapping("/addresses")
  public List<Row> addresses() {
    return db.rows("select * from addresses where user_id=? order by id desc", user());
  }

  @PostMapping("/addresses")
  @Transactional
  public Map<String, Long> address(@RequestBody @Valid Address a) {
    return Map.of(
        "id",
        db.insert(
            "insert into addresses(user_id,name,phone,street,city,state,pin) values(?,?,?,?,?,?,?)",
            user(),
            a.name,
            a.phone,
            a.street,
            a.city,
            a.state,
            a.pin));
  }

  @DeleteMapping("/addresses/{id}")
  public void forget(@PathVariable long id) {
    db.run("delete from addresses where user_id=? and id=?", user(), id);
  }
}
