-- Day 5：学习资料与切块元数据；向量本体存在 Milvus。
CREATE TABLE knowledge_document (
    id          TEXT PRIMARY KEY,
    path_id     TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    title       TEXT NOT NULL,
    filename    TEXT NOT NULL,
    file_type   TEXT NOT NULL,
    created_at  TEXT NOT NULL
);

CREATE INDEX ix_document_path ON knowledge_document(path_id);

CREATE TABLE knowledge_chunk (
    id           TEXT PRIMARY KEY,
    document_id  TEXT NOT NULL REFERENCES knowledge_document(id) ON DELETE CASCADE,
    seq          INTEGER NOT NULL,
    heading      TEXT NOT NULL DEFAULT '',
    content      TEXT NOT NULL,
    created_at   TEXT NOT NULL
);

CREATE INDEX ix_chunk_document ON knowledge_chunk(document_id, seq);
