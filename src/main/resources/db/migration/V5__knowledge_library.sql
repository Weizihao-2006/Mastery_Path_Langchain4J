-- Library：资料库与文档、路径与资料库的多对多关系。
-- 现有按 path_id 存的文档迁移为「每条路径一个资料库」。

CREATE TABLE knowledge_library (
    id          TEXT PRIMARY KEY,
    name        TEXT NOT NULL,
    created_at  TEXT NOT NULL
);

CREATE TABLE learning_path_library (
    id          TEXT PRIMARY KEY,
    path_id     TEXT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    library_id  TEXT NOT NULL REFERENCES knowledge_library(id) ON DELETE CASCADE,
    UNIQUE (path_id, library_id)
);

CREATE INDEX ix_path_library_path ON learning_path_library(path_id);
CREATE INDEX ix_path_library_library ON learning_path_library(library_id);

INSERT INTO knowledge_library (id, name, created_at)
SELECT 'lib-' || d.path_id,
       '资料库：' || COALESCE((SELECT p.topic FROM learning_path p WHERE p.id = d.path_id), d.path_id),
       strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
FROM (SELECT DISTINCT path_id FROM knowledge_document) d;

CREATE TABLE knowledge_document_new (
    id          TEXT PRIMARY KEY,
    library_id  TEXT NOT NULL REFERENCES knowledge_library(id) ON DELETE CASCADE,
    title       TEXT NOT NULL,
    filename    TEXT NOT NULL,
    file_type   TEXT NOT NULL,
    created_at  TEXT NOT NULL
);

INSERT INTO knowledge_document_new (id, library_id, title, filename, file_type, created_at)
SELECT id, 'lib-' || path_id, title, filename, file_type, created_at
FROM knowledge_document;

INSERT INTO learning_path_library (id, path_id, library_id)
SELECT lower(hex(randomblob(16))), d.path_id, 'lib-' || d.path_id
FROM (SELECT DISTINCT path_id FROM knowledge_document) d;

DROP TABLE knowledge_document;
ALTER TABLE knowledge_document_new RENAME TO knowledge_document;
CREATE INDEX ix_document_library ON knowledge_document(library_id);
