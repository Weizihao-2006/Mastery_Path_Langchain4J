package com.masterypath;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RunProgressMigrationTest {
    @Test
    void upgradesLegacyStepsWithoutLosingDuplicatePositions(@TempDir Path directory) throws Exception {
        String url = "jdbc:sqlite:" + directory.resolve("legacy.db");
        Flyway.configure().dataSource(url, null, null).target("12").load().migrate();
        try (var connection = DriverManager.getConnection(url); var db = connection.createStatement()) {
            db.execute("INSERT INTO learning_path VALUES ('p','Java','','t','t')");
            db.execute("INSERT INTO module VALUES ('m','p','基础',0,'t')");
            db.execute("""
                    INSERT INTO knowledge_point(id,module_id,title,type,mastery,mastered,created_at,updated_at)
                    VALUES ('k','m','集合','concept',0.8,1,'t','t')
                    """);
            db.execute("""
                    INSERT INTO learning_session(id,path_id,mode,knowledge_point_id,created_at,updated_at)
                    VALUES ('s','p','coach','k','t','t')
                    """);
            db.execute("""
                    INSERT INTO coach_run(id,path_id,knowledge_point_id,session_id,status,goal,mastery_start,
                                          mastery_target,created_at,updated_at)
                    VALUES ('r','p','k','s','RUNNING','练习',0,0.8,'t','t')
                    """);
            db.execute("""
                    INSERT INTO outline_draft_run(id,path_id,status,created_at,updated_at)
                    VALUES ('r','p','RUNNING','t','t')
                    """);
            for (String table : new String[]{"coach_step", "outline_draft_step"}) {
                db.execute("INSERT INTO " + table + "(run_id,step_index,type,title,content,created_at) VALUES "
                        + "('r',0,'EXPLAIN','','first','t'),('r',0,'EXPLAIN','','second','t')");
            }
        }

        Flyway.configure().dataSource(url, null, null).load().migrate();
        try (var connection = DriverManager.getConnection(url); var db = connection.createStatement()) {
            for (String table : new String[]{"coach_step", "outline_draft_step"}) {
                try (var steps = db.executeQuery("SELECT step_index,content FROM " + table + " ORDER BY id")) {
                    assertThat(steps.next()).isTrue();
                    assertThat(steps.getInt(1)).isZero();
                    assertThat(steps.getString(2)).isEqualTo("first");
                    assertThat(steps.next()).isTrue();
                    assertThat(steps.getInt(1)).isEqualTo(1);
                    assertThat(steps.getString(2)).isEqualTo("second");
                }
                assertThatThrownBy(() -> db.execute("UPDATE " + table + " SET step_index = 0"))
                        .isInstanceOf(SQLException.class).hasMessageContaining("UNIQUE");
            }
            assertThat(db.executeQuery("PRAGMA foreign_key_check").next()).isFalse();
        }
    }
}
