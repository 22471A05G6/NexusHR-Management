package com.hr_management.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoalCompletionRequest(
        @NotBlank @Size(max = 2000) String completionNotes
) {}
