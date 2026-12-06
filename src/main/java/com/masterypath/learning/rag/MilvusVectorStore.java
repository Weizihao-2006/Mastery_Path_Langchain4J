package com.masterypath.learning.rag;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * Milvus 向量的懒初始化封装。
 *
 * <p>只有真正上传或检索时才连接 Milvus，因此 Milvus 没启动时应用仍可正常启动。
 * 首次连接会按配置的维度自动创建 collection。
 */
@Component
public class MilvusVectorStore {

    private final String host;
    private final int port;
    private final String collection;
    private final int dimension;
    private volatile EmbeddingStore<TextSegment> store;

    public MilvusVectorStore(
            @Value("${masterypath.milvus.host}") String host,
            @Value("${masterypath.milvus.port}") int port,
            @Value("${masterypath.milvus.collection}") String collection,
            @Value("${masterypath.embedding.dimension}") int dimension) {
        this.host = host;
        this.port = port;
        this.collection = collection;
        this.dimension = dimension;
    }

    public void addAll(List<String> ids, List<Embedding> embeddings,
                       List<TextSegment> segments) {
        if (ids.isEmpty()) {
            return;
        }
        embeddingStore().addAll(ids, embeddings, segments);
    }

    public List<EmbeddingMatch<TextSegment>> search(Embedding query, List<String> libraryIds,
                                                    int maxResults) {
        if (libraryIds == null || libraryIds.isEmpty()) {
            return List.of();
        }
        Filter filter = libraryIds.size() == 1
                ? metadataKey("libraryId").isEqualTo(libraryIds.get(0))
                : metadataKey("libraryId").isIn(libraryIds.toArray(String[]::new));
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(query)
                .maxResults(maxResults)
                .filter(filter)
                .build();
        return embeddingStore().search(request).matches();
    }

    public void removeAll(List<String> ids) {
        if (!ids.isEmpty()) {
            embeddingStore().removeAll(ids);
        }
    }

    public void removeByDocumentId(String documentId) {
        embeddingStore().removeAll(metadataKey("documentId").isEqualTo(documentId));
    }

    /** 暴露给 EmbeddingStoreIngestor 使用。 */
    public EmbeddingStore<TextSegment> embeddingStore() {
        EmbeddingStore<TextSegment> current = store;
        if (current == null) {
            synchronized (this) {
                if (store == null) {
                    store = MilvusEmbeddingStore.builder()
                            .host(host)
                            .port(port)
                            .collectionName(collection)
                            .dimension(dimension)
                            .autoFlushOnInsert(true)
                            .build();
                }
                current = store;
            }
        }
        return current;
    }
}
