-- 第一版核心表：学习路径 → 模块 → 知识点；会话 → 消息；题目 → 作答。
-- 所有时间用 ISO-8601 文本，SQLite 可直接查看；主键用应用生成的 UUID。

CREATE TABLE learning_path (
    id          TEXT PRIMARY KEY,
    topic       TEXT NOT NULL,
    goal        TEXT NOT NULL DEFAULT '',
    created_at  TEXT NOT NULL,
    updated_at  TEXT NOT NULL
);

CREATE TABLE module (
    id          TEXT PRIMARY KEY,
    path_id     TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    title       TEXT NOT NULL,
    sort_order  INTEGER NOT NULL,
    created_at  TEXT NOT NULL
);

CREATE INDEX ix_module_path ON module(path_id, sort_order);

CREATE TABLE knowledge_point (
    id              TEXT PRIMARY KEY,
    module_id       TEXT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    title           TEXT NOT NULL,
    type            TEXT NOT NULL CHECK (type IN ('memory', 'procedure', 'concept', 'design')),
    mastery         REAL NOT NULL DEFAULT 0,
    mastered        INTEGER NOT NULL DEFAULT 0,
    review_due_at   TEXT,
    ease_factor     REAL NOT NULL DEFAULT 2.5,
    interval_days   INTEGER NOT NULL DEFAULT 0,
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL
);

CREATE INDEX ix_kp_module ON knowledge_point(module_id);
CREATE INDEX ix_kp_review_due ON knowledge_point(review_due_at);

CREATE TABLE learning_session (
    id          TEXT PRIMARY KEY,
    path_id     TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    mode        TEXT NOT NULL CHECK (mode IN ('outline', 'study', 'review')),
    title       TEXT NOT NULL DEFAULT '',
    created_at  TEXT NOT NULL,
    updated_at  TEXT NOT NULL
);

CREATE INDEX ix_session_path ON learning_session(path_id);

CREATE TABLE chat_message (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id  TEXT NOT NULL REFERENCES learning_session(id) ON DELETE CASCADE,
    role        TEXT NOT NULL CHECK (role IN ('user', 'assistant', 'system', 'tool')),
    content     TEXT NOT NULL,
    created_at  TEXT NOT NULL
);

CREATE INDEX ix_message_session ON chat_message(session_id, id);

CREATE TABLE question (
    id                  TEXT PRIMARY KEY,
    path_id             TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    knowledge_point_id  TEXT REFERENCES knowledge_point(id) ON DELETE SET NULL,
    session_id          TEXT REFERENCES learning_session(id) ON DELETE SET NULL,
    type                TEXT NOT NULL CHECK (type IN ('choice', 'short', 'open')),
    prompt              TEXT NOT NULL,
    options_json        TEXT,
    expected_answer     TEXT NOT NULL,
    explanation         TEXT NOT NULL DEFAULT '',
    created_at          TEXT NOT NULL
);

CREATE INDEX ix_question_path ON question(path_id);

CREATE TABLE question_attempt (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    question_id  TEXT NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    answer       TEXT NOT NULL,
    result       TEXT NOT NULL CHECK (result IN ('correct', 'partial', 'incorrect', 'ungraded')),
    grader       TEXT NOT NULL CHECK (grader IN ('engine', 'model', 'learner')),
    created_at   TEXT NOT NULL
);

CREATE INDEX ix_attempt_question ON question_attempt(question_id);
