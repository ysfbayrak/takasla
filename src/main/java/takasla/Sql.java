package takasla;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class Sql implements DisposableBean {

  private final JdbcTemplate jdbc;
  private final JdbcTemplate audit;
  private final HikariDataSource logPool;

  Sql(JdbcTemplate jdbc, DataSourceProperties config) {
    this.jdbc = jdbc;
    logPool = config.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    logPool.setMaximumPoolSize(3);
    logPool.setPoolName("sql-log");
    audit = new JdbcTemplate(logPool);
  }

  public void destroy() {
    logPool.close();
  }

  // Independent autocommit pool. Never route the audit INSERT through this gateway.
  private void log(String sql) {
    audit.update(
      "INSERT INTO sql_query_log(sql_text,executed_at) VALUES (?,?)",
      sql,
      new Timestamp(System.currentTimeMillis())
    );
  }

  List<Map<String, Object>> rows(String sql, Object... args) {
    log(sql);
    return jdbc.queryForList(sql, args);
  }

  Map<String, Object> one(String sql, Object... args) {
    return rows(sql, args)
      .stream()
      .findFirst()
      .orElseThrow(() -> Problem.missing());
  }

  int update(String sql, Object... args) {
    log(sql);
    return jdbc.update(sql, args);
  }

  long id(String sql, Object... args) {
    log(sql);
    return jdbc.queryForObject(sql, Long.class, args);
  }
}
