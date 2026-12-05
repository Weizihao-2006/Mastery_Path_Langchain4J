-- Day 4：学习会话绑定到具体知识点；为空表示按路径整体学习。
ALTER TABLE learning_session
    ADD COLUMN knowledge_point_id TEXT REFERENCES knowledge_point(id) ON DELETE SET NULL;

CREATE INDEX ix_session_knowledge_point
    ON learning_session(knowledge_point_id);
