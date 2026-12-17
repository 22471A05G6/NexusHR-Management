package com.hr_management.DTO;

import java.math.BigDecimal;

public record TrendPoint(String period, BigDecimal finalScore, Double feedbackAverage) {}