package com.hr_management.DTO;

import java.util.List;

public record LeaveBalanceResponse(int year, List<LeaveBalanceItem> balances) {}