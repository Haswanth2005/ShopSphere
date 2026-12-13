package in.shopsphere.service.impl;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Cart.*;
import in.shopsphere.enums.Status;
import in.shopsphere.exception.Problem;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@org.springframework.stereotype.Service
@lombok.RequiredArgsConstructor
public class Orders {
  private final Basket basket;
  private final Store db;
  private final Catalog catalog;

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public long place(Purchase b) {
    long cid = basket.cart(true);
    var address =
        db.one(
            "select concat_ws(', ',name,street,city,state,pin,phone) label from addresses where"
                + " id=? and user_id=?",
            b.addressId(),
            user());
    var lines = basket.saved();
    check(!lines.isEmpty(), "Your cart is empty.");
    var q = basket.calculate(lines, b.coupon(), b.shipping(), true);
    if (b.fail() && !b.method().equals("COD"))
      throw new Problem(402, "Simulated payment failed. No funds moved. Try another method.");
    long id =
        db.insert(
            "insert into"
                + " orders(user_id,address,shipping_method,status,subtotal,discount,shipping,tax,total)"
                + " values(?,?,?,'PENDING',?,?,?,?,?)",
            user(),
            address.str("label"),
            b.shipping(),
            q.subtotal(),
            q.discount(),
            q.shipping(),
            q.tax(),
            q.total());
    for (Row r : q.items()) {
      int n = (int) r.id("quantity");
      catalog.adjust(r.id("id"), -n, "Order #" + id);
      db.run(
          "insert into order_items(order_id,product_id,name,quantity,variant,price)"
              + " values(?,?,?,?,?,?)",
          id,
          r.id("id"),
          r.str("name"),
          n,
          r.str("variant"),
          r.get("price"));
    }
    if (q.couponId() != null)
      db.run(
          "insert into coupon_usage(user_id,coupon_id,order_id) values(?,?,?)",
          user(),
          q.couponId(),
          id);
    db.run(
        "insert into payments(order_id,method,status,amount) values(?,?,?,?)",
        id,
        b.method(),
        b.method().equals("COD") ? "DUE" : "SIMULATED_PAID",
        q.total());
    db.run("delete from cart_items where cart_id=?", cid);
    db.run(
        "insert into notifications(user_id,message) select user_id,? from user_roles where"
            + " role_id=2",
        "New order #" + id);
    return id;
  }

  @Transactional
  public void transition(long id, Status next, boolean staff) {
    Row o =
        staff
            ? db.one("select * from orders where id=? for update", id)
            : db.one("select * from orders where id=? and user_id=? for update", id, user());
    check(
        (staff || next == Status.CANCELLED) && Status.valueOf(o.str("status")).allows(next),
        "Invalid order transition.");
    if (next == Status.CANCELLED) {
      for (Row r : db.rows("select * from order_items where order_id=? order by product_id", id))
        catalog.adjust(r.id("product_id"), (int) r.id("quantity"), "Cancellation #" + id);
      db.run("update payments set status='VOID' where order_id=?", id);
      db.run("delete from coupon_usage where order_id=?", id);
    }
    if (next == Status.DELIVERED)
      db.run("update payments set status='SIMULATED_PAID' where order_id=?", id);
    db.run("update orders set status=? where id=?", next.name(), id);
    db.run(
        "insert into notifications(user_id,message) values(?,?)",
        o.id("user_id"),
        "Order #" + id + " · " + next.name());
  }

  public Row detail(long id, boolean staff) {
    String sql =
        "select o.*,pay.method,pay.status payment from orders o join payments pay on"
            + " pay.order_id=o.id where o.id=?";
    var o = staff ? db.one(sql, id) : db.one(sql + " and o.user_id=?", id, user());
    o.put(
        "items",
        db.rows(
            "select l.*,"
                + Catalog.PHOTO
                + " from order_items l join products p on l.product_id=p.id where order_id=?",
            id));
    return o;
  }
}
