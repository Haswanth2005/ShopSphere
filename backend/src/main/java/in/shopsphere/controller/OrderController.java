package in.shopsphere.controller;

import static in.shopsphere.utility.Session.*;

import in.shopsphere.dto.Cart.Purchase;
import in.shopsphere.enums.Status;
import in.shopsphere.mapper.Row;
import in.shopsphere.repository.*;
import in.shopsphere.service.impl.Orders;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@lombok.RequiredArgsConstructor
public class OrderController {
  private final Orders orders;
  private final Store db;

  @PostMapping("/orders")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public Row create(@RequestBody @Valid Purchase b) {
    return orders.detail(orders.place(b), false);
  }

  @GetMapping("/orders")
  public List<Row> list() {
    return db.rows("select * from orders where user_id=? order by id desc", user());
  }

  @GetMapping("/orders/{id}")
  public Row details(@PathVariable long id) {
    return orders.detail(id, false);
  }

  @PostMapping("/orders/{id}/cancel")
  public void cancel(@PathVariable long id) {
    orders.transition(id, Status.CANCELLED, false);
  }

  @GetMapping("/admin/orders")
  public List<Row> all(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "") String status,
      @RequestParam(required = false) Long customer) {
    return db.rows(
        "select o.*,u.name,u.email from orders o join users u on o.user_id=u.id where concat_ws('"
            + " ',o.id,u.email,u.name) like ? and (?='' or status=?) and (? is null or u.id=?)"
            + " order by o.id desc",
        "%" + q + "%",
        status,
        status,
        customer,
        customer);
  }

  @GetMapping("/admin/orders/{id}")
  public Row order(@PathVariable long id) {
    return orders.detail(id, true);
  }

  public record Change(@NotNull Status status) {}

  @PutMapping("/admin/orders/{id}/status")
  public void change(@PathVariable long id, @RequestBody @Valid Change b) {
    orders.transition(id, b.status, true);
  }
}
