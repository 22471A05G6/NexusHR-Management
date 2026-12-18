package com.hr_management.DTO;

public record EmployeeDirectoryItem(
        Long id,
        String firstName,
        String lastName,
        String designation,
        String departmentName,
        String status
) {}
