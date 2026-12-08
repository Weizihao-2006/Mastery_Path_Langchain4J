package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.Statement;

/**
 * SQLite 不能直接修改 CHECK 约束，需要重建 learning_session 表以加入 coach 模式。
 * 关闭外键检查，避免 DROP TABLE 时级联清空 chat_message / coach_run。
 */
public class V8__SessionCoachMode extends BaseJavaMigration {

    @Override
    public boolean canExecuteInTransaction() {
        return false;
    }

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys=OFF");
            statement.execute("DROP TABLE IF EXISTS learning_session_new");
            statement.execute("""
                    CREATE TABLE learning_session_new (
                        id                 TEXT PRIMARY KEY,
                        path_id            TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
                        mode               TEXT NOT NULL CHECK (mode IN ('outline', 'study', 'review', 'coach')),
                        title              TEXT NOT NULL DEFAULT '',
                        knowledge_point_id TEXT REFERENCES knowledge_point(id) ON DELETE SET NULL,
                        created_at         TEXT NOT NULL,
                        updated_at         TEXT NOT NULL
                    )
                    """);
            statement.execute("""
                    INSERT INTO learning_session_new
                        (id, path_id, mode, title, knowledge_point_id, created_at, updated_at)
                    SELECT id, path_id, mode, title, knowledge_point_id, created_at, updated_at
                    FROM learning_session
                    """);
            statement.execute("DROP TABLE learning_session");
            statement.execute("ALTER TABLE learning_session_new RENAME TO learning_session");
            statement.execute("CREATE INDEX ix_session_path ON learning_session(path_id)");
            statement.execute(
                    "CREATE INDEX ix_session_knowledge_point "
                            + "ON learning_session(knowledge_point_id)");
        } finally {
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys=ON");
            }
        }
    }
}
