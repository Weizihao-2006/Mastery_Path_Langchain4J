-- AI 学习教练：一次运行及其可观测的步骤轨迹
CREATE TABLE coach_run (
    id                    TEXT PRIMARY KEY,
    path_id               TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    knowledge_point_id    TEXT NOT NULL REFERENCES knowledge_point(id) ON DELETE CASCADE,
    session_id            TEXT NOT NULL REFERENCES learning_session(id) ON DELETE CASCADE,
    status                TEXT NOT NULL,
    goal                  TEXT NOT NULL,
    mastery_start         REAL NOT NULL,
    mastery_target        REAL NOT NULL,
    step_count            INTEGER NOT NULL DEFAULT 0,
    max_steps             INTEGER NOT NULL DEFAULT 12,
    consecutive_failures  INTEGER NOT NULL DEFAULT 0,
    pending_question_id   TEXT,
    stop_reason           TEXT,
    created_at            TEXT NOT NULL,
    updated_at            TEXT NOT NULL
);

CREATE INDEX ix_coach_run_active
    ON coach_run(path_id, knowledge_point_id, status);

CREATE TABLE coach_step (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    run_id      TEXT NOT NULL REFERENCES coach_run(id) ON DELETE CASCADE,
    step_index  INTEGER NOT NULL,
    type        TEXT NOT NULL,
    title       TEXT NOT NULL,
    content     TEXT NOT NULL,
    tone        TEXT,
    created_at  TEXT NOT NULL
);

CREATE INDEX ix_coach_step_run ON coach_step(run_id, step_index);
