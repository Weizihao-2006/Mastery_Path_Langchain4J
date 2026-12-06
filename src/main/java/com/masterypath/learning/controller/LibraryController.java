package com.masterypath.learning.controller;

import com.masterypath.learning.dto.CreateLibraryRequest;
import com.masterypath.learning.dto.LibraryView;
import com.masterypath.learning.rag.LibraryService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class LibraryController {

    private final LibraryService libraryService;

    @PostMapping("/libraries")
    public LibraryView create(@Valid @RequestBody CreateLibraryRequest request) {
        return libraryService.create(request.name());
    }

    @GetMapping("/libraries")
    public List<LibraryView> list() {
        return libraryService.list();
    }

    @DeleteMapping("/libraries/{libraryId}")
    public ResponseEntity<Void> delete(@PathVariable String libraryId) {
        libraryService.delete(libraryId);
        return ResponseEntity.noContent().build();
    }
}
