package in.shopsphere.mapper;

import java.sql.*;
import java.util.*;
import org.springframework.jdbc.core.RowMapper;

/** Named scalar projection, independent of persistence entities. */
public final class Row extends LinkedHashMap<String, Object> {
  public long id(String field) {
    return ((Number) get(field)).longValue();
  }

  public String str(String field) {
    return Objects.toString(get(field), "");
  }

  public static final RowMapper<Row> MAPPER =
      (rs, n) -> {
        var m = rs.getMetaData();
        var result = new Row();
        for (int i = 1; i <= m.getColumnCount(); i++) {
          Object v = rs.getObject(i);
          result.put(m.getColumnLabel(i), v instanceof Timestamp t ? t.toInstant() : v);
        }
        return result;
      };
}
