package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.Catalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@lombok.RequiredArgsConstructor
public class AdminController {
  private final Store db;
  private final Catalog catalog;
  private static final String RANGE =
      " where o.created_at>=? and o.created_at<date_add(?,interval 1 day) ";
  private static final String SALES = RANGE + " and o.status='DELIVERED' ";

  @GetMapping({"/dashboard", "/analytics"})
  public Row metrics(
      @RequestParam(defaultValue = "2000-01-01") LocalDate from,
      @RequestParam(defaultValue = "2100-01-01") LocalDate to) {
    check(!from.isAfter(to), "Choose a valid date range.");
    var r =
        db.one(
            "select count(*) orders,coalesce(sum(if(status='DELIVERED',total,0)),0)"
                + " revenue,coalesce(avg(if(status='DELIVERED',total,null)),0)"
                + " average,coalesce(sum(status='PENDING'),0)"
                + " pending,coalesce(sum(status='CANCELLED'),0) cancelled from orders o"
                + RANGE,
            from,
            to);
    r.put("customers", db.count("select count(*) from user_roles where role_id=1"));
    r.put("products", db.count("select count(*) from products where active"));
    r.put(
        "low",
        db.count(
            "select count(*) from inventory join products on products.id=product_id where active"
                + " and quantity<=5"));
    r.put(
        "monthly",
        db.rows(
            "select date_format(created_at,'%Y-%m') label,sum(total) amount from orders o"
                + SALES
                + "group by label order by label",
            from,
            to));
    r.put(
        "daily",
        db.rows(
            "select date_format(created_at,'%Y-%m-%d') label,count(*) amount from orders o"
                + RANGE
                + "group by label order by label",
            from,
            to));
    r.put(
        "registration",
        db.rows(
            "select date_format(created_at,'%Y-%m') label,count(*) amount from users o join"
                + " user_roles ur on ur.user_id=o.id "
                + RANGE
                + " and ur.role_id=1 group by label order by label",
            from,
            to));
    r.put(
        "distribution",
        db.rows(
            "select status label,count(*) amount from orders o" + RANGE + "group by status",
            from,
            to));
    String lines =
        " from orders o join order_items l on l.order_id=o.id join products p on p.id=l.product_id"
            + " join categories c on c.id=p.category_id ";
    r.put(
        "categories",
        db.rows(
            "select c.name label,sum(l.price*l.quantity) amount"
                + lines
                + SALES
                + "group by c.name order by amount desc",
            from,
            to));
    r.put(
        "top",
        db.rows(
            "select p.name label,sum(l.quantity) amount"
                + lines
                + SALES
                + "group by p.name order by amount desc limit 8",
            from,
            to));
    return r;
  }

  @GetMapping("/customers")
  public List<Row> customers(@RequestParam(defaultValue = "") String q) {
    return db.rows(
        "select u.id,u.name,u.email,u.active,count(o.id)"
            + " orders,coalesce(sum(if(o.status='DELIVERED',o.total,0)),0) spent from users u join"
            + " user_roles r on u.id=r.user_id left join orders o on u.id=o.user_id where"
            + " r.role_id=1 and concat_ws(' ',u.name,u.email) like ? group by u.id order by u.id"
            + " desc",
        "%" + q + "%");
  }

  @PutMapping("/customers/{id}")
  @Transactional
  public void toggle(@PathVariable long id, @RequestParam boolean active) {
    check(
        db.run(
                "update users u join user_roles r on r.user_id=u.id set u.active=? where u.id=? and"
                    + " r.role_id=1",
                active,
                id)
            == 1,
        "Customer not found.");
    if (!active) db.run("delete from refresh_tokens where user_id=?", id);
  }

  @GetMapping("/inventory")
  public List<Row> inventory(@RequestParam(defaultValue = "") String q) {
    return db.rows(
        "select p.id,p.name,i.quantity from inventory i join products p on p.id=i.product_id where"
            + " p.active and p.name like ? order by i.quantity,p.id",
        "%" + q + "%");
  }

  @GetMapping("/inventory/{id}")
  public List<Row> history(@PathVariable long id) {
    return db.rows("select * from inventory_transactions where product_id=? order by id desc", id);
  }

  public record Adjustment(
      @Positive long productId, int delta, @NotBlank @Size(max = 150) String reason) {}

  @PostMapping("/inventory/adjust")
  public void adjust(@Valid @RequestBody Adjustment a) {
    check(a.delta != 0, "Enter a nonzero change.");
    catalog.adjust(a.productId, a.delta, a.reason);
  }

  public record Coupon(
      @NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{1,32}") String code,
      @NotNull @Pattern(regexp = "FIXED|PERCENT") String kind,
      @NotNull @Positive BigDecimal amount,
      @NotNull @PositiveOrZero BigDecimal minimum,
      @NotNull @Positive BigDecimal cap,
      @NotNull LocalDate expires,
      @Positive int max_uses,
      boolean active) {}

  @GetMapping("/coupons")
  public List<Row> coupons() {
    return db.rows(
        "select c.*,(select count(*) from coupon_usage where coupon_id=c.id) used from coupons c"
            + " order by id desc");
  }

  @PostMapping("/coupons")
  public void coupon(@Valid @RequestBody Coupon b) {
    db.run(
        "insert into coupons(code,kind,amount,minimum,cap,expires,max_uses,active)"
            + " values(?,?,?,?,?,?,?,?)",
        b.code,
        b.kind,
        b.amount,
        b.minimum,
        b.cap,
        b.expires,
        b.max_uses,
        b.active);
  }

  @PutMapping("/coupons/{id}")
  public void coupon(@PathVariable long id, @Valid @RequestBody Coupon b) {
    db.run(
        "update coupons set code=?,kind=?,amount=?,minimum=?,cap=?,expires=?,max_uses=?,active=?"
            + " where id=?",
        b.code,
        b.kind,
        b.amount,
        b.minimum,
        b.cap,
        b.expires,
        b.max_uses,
        b.active,
        id);
  }
}
