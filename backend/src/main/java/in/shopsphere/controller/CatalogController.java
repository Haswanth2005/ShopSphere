package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Page;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.Catalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@lombok.RequiredArgsConstructor
public class CatalogController {
  private final Store db;
  private final Catalog catalog;

  @GetMapping({"/products", "/products/search", "/products/trending"})
  public Page<Row> products(@RequestParam Map<String, String> filters) {
    return catalog.find(filters, false);
  }

  @GetMapping("/products/featured")
  public Page<Row> featured() {
    return catalog.find(Map.of("featured", "1"), false);
  }

  @GetMapping("/products/{id}")
  public Row product(@PathVariable long id) {
    return catalog.detail(id, false);
  }

  @GetMapping("/products/{id}/related")
  public List<Row> related(@PathVariable long id) {
    return products(
            Map.of("category", product(id).str("category_id"), "exclude", "" + id, "size", "4"))
        .items();
  }

  @PostMapping("/recent/{id}")
  public void view(@PathVariable long id) {
    db.run(
        "insert into recently_viewed_products(user_id,product_id) values(?,?) on duplicate key"
            + " update viewed_at=now()",
        user(),
        id);
  }

  @GetMapping("/recent")
  public List<Row> recent() {
    return db.rows(
        Catalog.FIELDS
            + Catalog.FROM
            + " join recently_viewed_products v on v.product_id=p.id where v.user_id=? and p.active"
            + " order by v.viewed_at desc,v.id desc limit 5",
        user());
  }

  @GetMapping("/categories")
  public List<Row> categories() {
    return db.rows("select * from categories order by id");
  }

  @GetMapping("/categories/{id}")
  public Row category(@PathVariable long id) {
    return db.one("select * from categories where id=?", id);
  }

  @GetMapping("/brands")
  public List<Row> brands() {
    return db.rows("select * from brands order by name");
  }

  @GetMapping("/offers")
  public List<Row> offers() {
    return db.rows(
        "select * from coupons c where active and expires>=curdate() and (select count(*) from"
            + " coupon_usage where coupon_id=c.id)<max_uses");
  }

  public record Review(@Min(1) @Max(5) int rating, @NotBlank @Size(max = 1500) String body) {}

  @GetMapping("/products/{id}/reviews")
  public List<Row> reviews(@PathVariable long id) {
    return db.rows(
        "select r.id,r.body,r.rating,u.name,r.created_at from reviews r join users u on"
            + " u.id=r.user_id where product_id=? order by r.id desc",
        id);
  }

  @GetMapping("/reviews")
  public List<Row> mine() {
    return db.rows(
        "select r.*,p.name from reviews r join products p on p.id=r.product_id where user_id=?",
        user());
  }

  @PostMapping("/products/{id}/reviews")
  public void review(@PathVariable long id, @RequestBody @Valid Review b) {
    product(id);
    db.run(
        "insert into reviews(product_id,user_id,body,rating) values(?,?,?,?)",
        id,
        user(),
        b.body,
        b.rating);
  }

  @PutMapping("/reviews/{id}")
  public void edit(@PathVariable long id, @RequestBody @Valid Review b) {
    check(
        db.run(
                "update reviews set body=?,rating=? where id=? and user_id=?",
                b.body,
                b.rating,
                id,
                user())
            == 1,
        "Review not found.");
  }

  @DeleteMapping("/reviews/{id}")
  public void delete(@PathVariable long id) {
    db.run("delete from reviews where id=? and user_id=?", id, user());
  }
}
