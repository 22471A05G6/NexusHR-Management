package com.hr_management.DTO;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GoalSetRequest(
        @NotNull Long employeeId,
        @NotNull @Pattern(regexp = "^\\d{4}-(H[12]|Q[1-4])$",
                message = "must look like 2026-H2 or 2026-Q4") String period,
        @NotEmpty @Size(max = 10) List<@Valid GoalInput> goals,
        @Size(max = 500) String summary
) {}