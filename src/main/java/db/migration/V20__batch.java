package db.migration;

import org.flywaydb.core.api.migration.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

public class V20__batch extends BaseJavaMigration {
  public void migrate(Context context) throws Exception {
    var c = context.getConnection();
    String vendor = c.getMetaData().getDatabaseProductName().equals("Oracle") ? "oracle" : "h2";
    ScriptUtils.executeSqlScript(
        c, new ClassPathResource("org/springframework/batch/core/schema-" + vendor + ".sql"));
  }
}
