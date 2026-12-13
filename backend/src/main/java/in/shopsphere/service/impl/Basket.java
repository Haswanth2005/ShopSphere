package in.shopsphere.service.impl;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Cart.*;
import in.shopsphere.exception.Problem;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.Pricing;
import jakarta.validation.constraints.*;
import java.math.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@org.springframework.stereotype.Service
@lombok.RequiredArgsConstructor
public class Basket implements Pricing {
  private final Store db;

  public long cart(boolean lock) {
    return db.one("select id from carts where user_id=?" + (lock ? " for update" : ""), user())
        .id("id");
  }

  public List<Row> list() {
    return db.rows(
        "select l.id,l.product_id productId,l.quantity,l.variant,p.name,p.price,p.active,i.quantity"
            + " stock,"
            + Catalog.PHOTO
            + " from cart_items l join products p on l.product_id=p.id join inventory i on"
            + " i.product_id=p.id where cart_id=? order by p.id,l.id",
        cart(false));
  }

  public List<Item> saved() {
    return list().stream()
        .map(r -> new Item(r.id("productId"), (int) r.id("quantity"), r.str("variant")))
        .toList();
  }

  @Transactional
  public void add(List<Item> lines, boolean merge) {
    long cid = cart(true);
    for (Item item : lines) {
      var stock =
          db.rows(
              "select i.quantity from products p join inventory i on i.product_id=p.id where"
                  + " p.active and p.id=?",
              item.productId());
      if (stock.isEmpty() || !valid(item)) {
        if (merge) continue;
        throw new Problem("Product or option unavailable.");
      }
      long existing =
          db.count(
              "select coalesce(sum(quantity),0) from cart_items where cart_id=? and product_id=?",
              cid,
              item.productId());
      int qty =
          (int) Math.min(item.quantity(), Math.min(99, stock.getFirst().id("quantity")) - existing);
      if (merge && qty <= 0) continue;
      check(merge || qty == item.quantity(), "Not enough stock.");
      db.run(
          "insert into cart_items(cart_id,product_id,quantity,variant) values(?,?,?,?) on duplicate"
              + " key update quantity=quantity+?",
          cid,
          item.productId(),
          qty,
          item.variant(),
          qty);
    }
    check(
        db.count("select count(*) from cart_items where cart_id=?", cid) <= 100,
        "Cart limit reached.");
  }

  private boolean valid(Item l) {
    return l.variant().isBlank()
        ? db.count("select count(*) from product_variants where product_id=?", l.productId()) == 0
        : db.count(
                "select count(*) from product_variants where product_id=? and label=?",
                l.productId(),
                l.variant())
            == 1;
  }

  public Quote calculate(List<Item> lines, String code, String delivery, boolean lock) {
    var items = new ArrayList<Row>();
    var qty = new HashMap<Long, Integer>();
    BigDecimal sum = BigDecimal.ZERO, discount = BigDecimal.ZERO;
    Long coupon = null;
    for (Item line : lines.stream().sorted(Comparator.comparingLong(Item::productId)).toList()) {
      var row =
          db.one(
              "select p.id,p.name,p.active,p.price,i.quantity stock,"
                  + Catalog.PHOTO
                  + " from products p join inventory i on i.product_id=p.id where p.id=?"
                  + (lock ? " for update" : ""),
              line.productId());
      check(
          Boolean.TRUE.equals(row.get("active")) && valid(line),
          "Item unavailable. Remove it and choose another option.");
      check(
          qty.merge(line.productId(), line.quantity(), Integer::sum) <= row.id("stock"),
          "Insufficient stock for " + row.str("name"));
      row.put("variant", line.variant());
      row.put("quantity", line.quantity());
      items.add(row);
      sum = sum.add(((BigDecimal) row.get("price")).multiply(BigDecimal.valueOf(line.quantity())));
    }
    if (code != null && !code.isBlank()) {
      var options =
          db.rows(
              "select * from coupons where code=? and active and expires>=curdate()"
                  + (lock ? " for update" : ""),
              code.strip());
      check(!options.isEmpty(), "Invalid or expired coupon.");
      var c = options.getFirst();
      coupon = c.id("id");
      check(
          sum.compareTo((BigDecimal) c.get("minimum")) >= 0,
          "Minimum spend is ₹" + c.str("minimum"));
      check(
          db.count("select count(*) from coupon_usage where coupon_id=?", coupon)
              < c.id("max_uses"),
          "Coupon fully used.");
      var amount = (BigDecimal) c.get("amount");
      discount =
          (c.str("kind").equals("PERCENT") ? sum.multiply(amount).movePointLeft(2) : amount)
              .min(sum)
              .min((BigDecimal) c.get("cap"))
              .setScale(2, RoundingMode.HALF_UP);
    }
    BigDecimal shipping =
        BigDecimal.valueOf(
            items.isEmpty()
                ? 0
                : "EXPRESS".equals(delivery)
                    ? 149
                    : sum.compareTo(BigDecimal.valueOf(999)) > 0 ? 0 : 79);
    var net = sum.subtract(discount);
    var tax = net.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP);
    return new Quote(items, sum, discount, shipping, tax, net.add(shipping).add(tax), coupon);
  }
}
