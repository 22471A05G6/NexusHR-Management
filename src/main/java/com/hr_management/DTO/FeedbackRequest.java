package com.hr_management.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FeedbackRequest(
        @NotNull Long employeeId,
        @NotNull @Pattern(regexp = "^\\d{4}-(H[12]|Q[1-4])$",
                message = "must look like 2026-H2 or 2026-Q4") String period,
        @NotNull @Min(1) @Max(5) Integer rating,
        @Size(max = 500) String comment
) {}