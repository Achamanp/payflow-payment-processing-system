package db.migration;

import org.flywaydb.core.api.migration.*;

public class V21__protect_journal extends BaseJavaMigration {
  public void migrate(Context context) throws Exception {
    var connection = context.getConnection();
    if (!connection.getMetaData().getDatabaseProductName().equals("Oracle")) return;
    try (var sql = connection.createStatement()) {
      for (String table : new String[] {"PF_JOURNAL_ENTRY", "PF_JOURNAL_LINE"}) {
        sql.execute(
            "CREATE OR REPLACE TRIGGER "
                + table
                + "_GUARD BEFORE UPDATE OR DELETE ON "
                + table
                + " BEGIN RAISE_APPLICATION_ERROR(-20001, 'Posted journals are immutable. Use a"
                + " reversal.'); END;");
      }
    }
  }
}
