package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Page;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.Catalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@lombok.RequiredArgsConstructor
@Transactional
public class MerchandiseController {
  private final Store db;
  private final Catalog catalog;

  public record Product(
      @NotBlank @Size(max = 140) String name,
      @NotBlank String description,
      @NotBlank @Size(max = 1500) String specs,
      long category_id,
      long brand_id,
      @NotNull @Positive @Digits(integer = 9, fraction = 2) BigDecimal price,
      @NotNull @Positive @Digits(integer = 9, fraction = 2) BigDecimal original,
      boolean active,
      boolean featured,
      @Min(0) @Max(10000000) int stock,
      @NotEmpty @Size(max = 8) List<@NotBlank @Size(max = 500) String> images,
      @NotNull @Size(max = 25) List<@NotBlank @Size(max = 70) String> variants) {}

  public record Group(
      @NotBlank @Size(max = 80) String name,
      @Size(max = 1000) String description,
      String image,
      Long parent_id) {}

  private void image(String url) {
    check(
        url != null && url.matches("(/assets/|/uploads/)[a-zA-Z0-9_-]+[.](png|jpg|webp)"),
        "Choose an uploaded image.");
  }

  @GetMapping("/products")
  public Page<Row> products(@RequestParam Map<String, String> f) {
    return catalog.find(f, true);
  }

  @GetMapping("/products/{id}")
  public Row product(@PathVariable long id) {
    return catalog.detail(id, true);
  }

  @PostMapping("/products")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public Row create(@Valid @RequestBody Product b) {
    return save(null, b);
  }

  @PutMapping("/products/{id}")
  public Row save(@PathVariable Long id, @Valid @RequestBody Product b) {
    check(b.original.compareTo(b.price) >= 0, "Original price must cover sale price.");
    String set =
        "products set"
            + " name=?,description=?,specs=?,category_id=?,brand_id=?,price=?,original=?,active=?,featured=?";
    if (id == null) {
      id =
          db.insert(
              "insert into " + set,
              b.name,
              b.description,
              b.specs,
              b.category_id,
              b.brand_id,
              b.price,
              b.original,
              b.active,
              b.featured);
      db.run("insert into inventory(product_id,quantity) values(?,0)", id);
    } else
      db.run(
          "update " + set + " where id=?",
          b.name,
          b.description,
          b.specs,
          b.category_id,
          b.brand_id,
          b.price,
          b.original,
          b.active,
          b.featured,
          id);
    int delta =
        b.stock
            - (int)
                db.one("select quantity from inventory where product_id=? for update", id)
                    .id("quantity");
    if (delta != 0) catalog.adjust(id, delta, "Admin set stock");
    db.run("delete from product_images where product_id=?", id);
    db.run("delete from product_variants where product_id=?", id);
    for (String url : b.images) {
      image(url);
      db.run("insert into product_images(product_id,url) values(?,?)", id, url);
    }
    for (String v : b.variants)
      db.run("insert into product_variants(product_id,label) values(?,?)", id, v);
    return product(id);
  }

  @DeleteMapping("/products/{id}")
  public void archive(@PathVariable long id) {
    db.run("update products set active=false where id=?", id);
  }

  @PostMapping("/categories")
  public void category(@RequestBody @Valid Group b) {
    image(b.image);
    db.run(
        "insert into categories(name,description,image,parent_id) values(?,?,?,?)",
        b.name,
        b.description,
        b.image,
        b.parent_id);
  }

  @PutMapping("/categories/{id}")
  public void change(@PathVariable long id, @RequestBody @Valid Group b) {
    image(b.image);
    Long parent = b.parent_id;
    while (parent != null) {
      check(parent != id, "Invalid parent.");
      parent =
          (Long)
              db.one("select parent_id from categories where id=? for update", parent)
                  .get("parent_id");
    }
    db.run(
        "update categories set name=?,description=?,image=?,parent_id=? where id=?",
        b.name,
        b.description,
        b.image,
        b.parent_id,
        id);
  }

  @DeleteMapping("/categories/{id}")
  public void delete(@PathVariable long id) {
    db.run("delete from categories where id=?", id);
  }

  @PostMapping("/brands")
  public void brand(@RequestBody @Valid Group b) {
    db.run("insert into brands(name) values(?)", b.name);
  }

  @PutMapping("/brands/{id}")
  public void brand(@PathVariable long id, @RequestBody @Valid Group b) {
    db.run("update brands set name=? where id=?", b.name, id);
  }

  @DeleteMapping("/brands/{id}")
  public void remove(@PathVariable long id) {
    db.run("delete from brands where id=?", id);
  }
}
