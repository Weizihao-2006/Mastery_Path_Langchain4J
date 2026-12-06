package com.masterypath.learning.rag;

import com.masterypath.learning.dto.DocumentView;
import com.masterypath.learning.entity.KnowledgeDocument;
import com.masterypath.learning.entity.LearningSession;
import com.masterypath.learning.entity.PathLibrary;
import com.masterypath.learning.repository.KnowledgeDocumentRepository;
import com.masterypath.learning.repository.KnowledgeLibraryRepository;
import com.masterypath.learning.repository.LearningSessionRepository;
import com.masterypath.learning.repository.PathLibraryRepository;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class KnowledgeDocumentService {

    private static final DocumentSplitter SPLITTER = DocumentSplitters.recursive(800, 80);
    private static final int RETRIEVAL_TOP_K = 4;
    private static final int MAX_CONTEXT_CHARS = 4000;

    private final LearningSessionRepository sessionRepository;
    private final KnowledgeLibraryRepository libraryRepository;
    private final KnowledgeDocumentRepository documentRepository;
    private final PathLibraryRepository pathLibraries;
    private final DocumentTextExtractor extractor;
    private final EmbeddingModel embeddingModel;
    private final MilvusVectorStore vectorStore;

    public DocumentView upload(String libraryId, MultipartFile file) {
        requireLibrary(libraryId);
        DocumentTextExtractor.ExtractedDocument extracted = extractor.extract(file);

        KnowledgeDocument document = KnowledgeDocument.create(libraryId, extracted.title(),
                extracted.filename(), extracted.fileType());
        Metadata metadata = Metadata.from(Map.of(
                "libraryId", libraryId,
                "documentId", document.getId(),
                "documentTitle", extracted.title()));

        try {
            EmbeddingStoreIngestor.builder()
                    .documentSplitter(SPLITTER)
                    .embeddingModel(embeddingModel)
                    .embeddingStore(vectorStore.embeddingStore())
                    .build()
                    .ingest(Document.from(extracted.text(), metadata));
        } catch (RuntimeException e) {
            log.error("document ingestion failed: {}", e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "建立索引失败: " + e.getMessage(), e);
        }

        try {
            documentRepository.save(document);
        } catch (RuntimeException e) {
            vectorStore.removeByDocumentId(document.getId());
            throw e;
        }
        return view(document);
    }

    public List<DocumentView> list(String libraryId) {
        requireLibrary(libraryId);
        return documentRepository.findByLibraryIdOrderByCreatedAtDesc(libraryId).stream()
                .map(KnowledgeDocumentService::view)
                .toList();
    }

    public void delete(String documentId) {
        KnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "document not found: " + documentId));
        try {
            vectorStore.removeByDocumentId(documentId);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Milvus 删除失败: " + e.getMessage(), e);
        }
        documentRepository.delete(document);
    }

    /** 给导师回合用的检索上下文；任何一步失败都返回空串，不阻塞对话。 */
    public String contextForSession(String sessionId, String query) {
        LearningSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "session not found: " + sessionId));
        List<String> libraryIds = pathLibraries.findByPathId(session.getPathId()).stream()
                .map(PathLibrary::getLibraryId)
                .toList();
        return context(libraryIds, query);
    }

    public String context(List<String> libraryIds, String query) {
        if (libraryIds == null || libraryIds.isEmpty()
                || query == null || query.isBlank()
                || !documentRepository.existsByLibraryIdIn(libraryIds)) {
            return "";
        }
        Embedding queryEmbedding;
        try {
            queryEmbedding = embeddingModel.embed(query).content();
        } catch (RuntimeException e) {
            log.warn("embedding query failed: {}", e.getMessage());
            return "";
        }
        List<EmbeddingMatch<TextSegment>> matches;
        try {
            matches = vectorStore.search(queryEmbedding, libraryIds, RETRIEVAL_TOP_K);
        } catch (RuntimeException e) {
            log.warn("milvus search failed: {}", e.getMessage());
            return "";
        }

        StringBuilder context = new StringBuilder();
        int index = 1;
        for (EmbeddingMatch<TextSegment> match : matches) {
            if (context.length() >= MAX_CONTEXT_CHARS) {
                break;
            }
            TextSegment segment = match.embedded();
            String title = segment.metadata().getString("documentTitle");
            context.append("[资料").append(index++).append("]");
            if (title != null && !title.isBlank()) {
                context.append(" 《").append(title).append("》");
            }
            context.append("\n").append(segment.text()).append("\n\n");
        }
        return context.toString().strip();
    }

    private void requireLibrary(String libraryId) {
        if (!libraryRepository.existsById(libraryId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "library not found: " + libraryId);
        }
    }

    private static DocumentView view(KnowledgeDocument document) {
        return new DocumentView(document.getId(), document.getTitle(),
                document.getFilename(), document.getFileType(), document.getCreatedAt());
    }
}
