package com.hr_management.DTO;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record RatingsRequest(
        @NotEmpty List<@jakarta.validation.Valid GoalRating> ratings,
        @Size(max = 500) String summary
) {}