package com.masterypath.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AttemptRequest(@NotBlank @Size(max = 4000) String answer) {
}
