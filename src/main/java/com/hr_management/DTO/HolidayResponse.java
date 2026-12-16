package com.hr_management.DTO;

import java.time.LocalDate;

public record HolidayResponse(Long id, LocalDate date, String name) {}