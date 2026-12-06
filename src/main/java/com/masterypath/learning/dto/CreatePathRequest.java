package com.masterypath.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreatePathRequest(
        @NotBlank @Size(max = 200) String topic,
        @Size(max = 1000) String goal,
        List<String> libraryIds) {
}
