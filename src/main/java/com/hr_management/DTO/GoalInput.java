package com.hr_management.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GoalInput(
        @NotBlank @Size(max = 150) String title,
        @NotNull @Min(1) @Max(100) Integer weight,
        @Min(1) @Max(5) Integer rating
) {}