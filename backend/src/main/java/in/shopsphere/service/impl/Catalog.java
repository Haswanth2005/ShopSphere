package in.shopsphere.service.impl;

import static in.shopsphere.exception.Problem.check;
import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Page;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.specification.Filters;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@org.springframework.stereotype.Service
@lombok.RequiredArgsConstructor
public class Catalog {
  private final Store db;
  public static final String PHOTO =
      "(select url from product_images where product_id=p.id order by id limit 1) image";
  public static final String FIELDS =
      "select p.*,b.name brand,c.name category,i.quantity stock,s.rating,s.reviews,s.sold," + PHOTO;
  public static final String FROM =
      " from products p join brands b on b.id=p.brand_id join categories c on c.id=p.category_id"
          + " join inventory i on i.product_id=p.id join product_stats s on s.id=p.id ";

  public Page<Row> find(Map<String, String> query, boolean management) {
    var f = new Filters(query, management);
    var args = f.args.toArray();
    var list =
        db.rows(
            FIELDS
                + FROM
                + f.where
                + " order by "
                + f.sort
                + ",p.id desc limit "
                + f.size
                + " offset "
                + (f.page - 1) * f.size,
            args);
    return new Page<>(list, db.count("select count(*)" + FROM + f.where, args), f.page, f.size);
  }

  public Row detail(long id, boolean management) {
    var p = db.one(FIELDS + FROM + " where p.id=?" + (management ? "" : " and p.active"), id);
    p.put(
        "images",
        db.rows("select url from product_images where product_id=? order by id", id).stream()
            .map(x -> x.str("url"))
            .toList());
    p.put(
        "variants",
        db.rows("select label from product_variants where product_id=? order by id", id).stream()
            .map(x -> x.str("label"))
            .toList());
    return p;
  }

  @Transactional
  public void adjust(long id, int delta, String reason) {
    check(
        db.run(
                "update inventory set quantity=quantity+? where product_id=? and quantity+? between"
                    + " 0 and 10000000",
                delta,
                id,
                delta)
            == 1,
        "Insufficient stock or invalid inventory.");
    db.run(
        "insert into inventory_transactions(product_id,delta,reason) values(?,?,?)",
        id,
        delta,
        reason);
  }
}
