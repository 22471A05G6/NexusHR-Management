package com.hr_management.DTO;

public record LeaveBalanceItem(String type, int entitled, long approved, long pending, long remaining) {}