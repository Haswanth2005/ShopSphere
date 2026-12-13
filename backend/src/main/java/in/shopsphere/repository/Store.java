package in.shopsphere.repository;

import in.shopsphere.exception.Problem;
import in.shopsphere.mapper.Row;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@lombok.RequiredArgsConstructor
public class Store {
  private final JdbcTemplate jdbc;

  public List<Row> rows(String sql, Object... args) {
    return jdbc.query(sql, Row.MAPPER, args);
  }

  public Row one(String sql, Object... args) {
    return rows(sql, args).stream()
        .findFirst()
        .orElseThrow(() -> new Problem(404, "Record not found."));
  }

  public long count(String sql, Object... args) {
    return jdbc.queryForObject(sql, Long.class, args);
  }

  public int run(String sql, Object... args) {
    return jdbc.update(sql, args);
  }

  // Only called inside a transaction, on the connection that performed the insert.
  public long insert(String sql, Object... args) {
    run(sql, args);
    return count("select last_insert_id()");
  }
}
