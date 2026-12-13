package in.shopsphere.specification;

import java.math.BigDecimal;
import java.util.*;

public class Filters {
  public final List<Object> args = new ArrayList<>();
  public String where, sort;
  public int page, size;

  public Filters(Map<String, String> f, boolean management) {
    where = management ? " where true" : " where p.active";
    for (var pair :
        Map.of(
                "category",
                "p.category_id=",
                "brand",
                "p.brand_id=",
                "min",
                "p.price>=",
                "max",
                "p.price<=",
                "rating",
                "s.rating>=",
                "discount",
                "(p.original-p.price)*100/p.original>=",
                "id",
                "p.id=")
            .entrySet()) {
      var v = f.get(pair.getKey());
      if (v != null && !v.isBlank()) {
        where += " and " + pair.getValue() + "?";
        args.add(new BigDecimal(v));
      }
    }
    if (f.containsKey("stock")) where += " and i.quantity>0";
    if (f.containsKey("featured")) where += " and p.featured";
    if (f.containsKey("exclude")) {
      where += " and p.id<>?";
      args.add(Long.parseLong(f.get("exclude")));
    }
    if (f.containsKey("q")) {
      where += " and concat_ws(' ',p.name,b.name,c.name,p.specs) like ?";
      args.add("%" + f.get("q").strip() + "%");
    }
    sort =
        switch (f.getOrDefault("sort", "")) {
          case "low" -> "p.price";
          case "high" -> "p.price desc";
          case "rating" -> "s.rating desc,s.reviews desc";
          case "new" -> "p.created_at desc";
          case "popular" -> "s.sold desc";
          default -> "p.featured desc,s.sold desc";
        };
    page = Math.clamp(Integer.parseInt(f.getOrDefault("page", "1")), 1, 100000);
    size = Math.clamp(Integer.parseInt(f.getOrDefault("size", "12")), 1, 48);
  }
}
