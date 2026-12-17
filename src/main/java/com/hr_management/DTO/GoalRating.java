package com.hr_management.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GoalRating(
        @NotNull Long goalId,
        @NotNull @Min(1) @Max(5) Integer rating
) {}