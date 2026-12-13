package in.shopsphere.dto;

import in.shopsphere.mapper.Row;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;

public final class Cart {
  public record Item(
      @Positive long productId, @Min(1) @Max(99) int quantity, @Size(max = 70) String variant) {
    public Item {
      variant = Objects.requireNonNullElse(variant, "");
    }
  }

  public record Request(
      @NotNull @Size(max = 100) List<@NotNull @Valid Item> items,
      @Size(max = 32) String coupon,
      String shipping) {}

  public record Purchase(
      @Positive long addressId,
      @Pattern(regexp = "STANDARD|EXPRESS") @NotNull String shipping,
      @NotNull @Pattern(regexp = "COD|CARD|UPI") String method,
      @Size(max = 32) String coupon,
      boolean fail) {}

  public record Quote(
      List<Row> items,
      BigDecimal subtotal,
      BigDecimal discount,
      BigDecimal shipping,
      BigDecimal tax,
      BigDecimal total,
      Long couponId) {}
}
