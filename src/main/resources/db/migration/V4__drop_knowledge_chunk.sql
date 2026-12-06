-- 方案 B：切块与向量写入交给 LangChain4j EmbeddingStoreIngestor。
-- chunk 元数据不再落 SQLite；删除时按 Milvus metadata 里的 documentId 过滤。
DROP TABLE IF EXISTS knowledge_chunk;
