package com.hr_management.DTO;

import java.util.List;

public record FeedbackSummary(String period, double averageRating, long responses, List<String> comments) {}