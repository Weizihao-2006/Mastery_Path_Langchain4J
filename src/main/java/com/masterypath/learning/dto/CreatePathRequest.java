package com.masterypath.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePathRequest(
        @NotBlank @Size(max = 200) String topic,
        @Size(max = 1000) String goal) {
}
