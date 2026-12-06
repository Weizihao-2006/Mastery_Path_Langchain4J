package com.masterypath.learning.controller;

import com.masterypath.learning.dto.DocumentView;
import com.masterypath.learning.rag.KnowledgeDocumentService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class KnowledgeDocumentController {

    private final KnowledgeDocumentService documentService;

    @PostMapping(value = "/libraries/{libraryId}/documents",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentView upload(@PathVariable String libraryId,
                               @RequestParam("file") MultipartFile file) {
        return documentService.upload(libraryId, file);
    }

    @GetMapping("/libraries/{libraryId}/documents")
    public List<DocumentView> list(@PathVariable String libraryId) {
        return documentService.list(libraryId);
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Void> delete(@PathVariable String documentId) {
        documentService.delete(documentId);
        return ResponseEntity.noContent().build();
    }
}
