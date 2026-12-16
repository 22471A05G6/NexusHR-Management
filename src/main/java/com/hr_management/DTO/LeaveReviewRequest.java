package com.hr_management.DTO;

import jakarta.validation.constraints.Size;

public record LeaveReviewRequest(@Size(max = 255) String comment) {}