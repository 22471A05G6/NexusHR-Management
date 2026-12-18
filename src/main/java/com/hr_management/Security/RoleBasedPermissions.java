package com.hr_management.Security;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.hr_management.ENUM.Permission;
import com.hr_management.ENUM.Role;

public class RoleBasedPermissions {

    public static Map<Role, Set<Permission>> getRoleBasedPermissions() {
        Map<Role, Set<Permission>> perm = new EnumMap<>(Role.class);

        perm.put(Role.ADMIN, EnumSet.of(
                Permission.CREATE_EMPLOYEE,
                Permission.UPDATE_EMPLOYEE,
                Permission.DELETE_EMPLOYEE,
                Permission.VIEW_EMPLOYEE,
                Permission.VIEW_ALL_ATTENDANCE,
                Permission.APPROVE_LEAVE,
                Permission.APPROVE_WFH,
                Permission.VIEW_HOLIDAY,
                Permission.MANAGE_HOLIDAY,
                Permission.RUN_PAYROLL,
                Permission.VIEW_PAYROLL,
                Permission.MANAGE_PERFORMANCE,
                Permission.VIEW_PERFORMANCE,
                Permission.VIEW_ANALYTICS));

        perm.put(Role.HR, EnumSet.of(
                Permission.CREATE_EMPLOYEE,
                Permission.UPDATE_EMPLOYEE,
                Permission.VIEW_EMPLOYEE,
                Permission.APPLY_LEAVE,
                Permission.APPROVE_LEAVE,
                Permission.VIEW_ATTENDANCE,
                Permission.MARK_ATTENDANCE,
                Permission.VIEW_ALL_ATTENDANCE,
                Permission.VIEW_HOLIDAY,
                Permission.MANAGE_HOLIDAY,
                Permission.APPLY_WFH,
                Permission.APPROVE_WFH,
                Permission.VIEW_PAYROLL,
                Permission.MANAGE_PERFORMANCE,
                Permission.VIEW_PERFORMANCE,
                Permission.GIVE_FEEDBACK,
                Permission.VIEW_ANALYTICS));

        perm.put(Role.EMPLOYEE, EnumSet.of(
                Permission.APPLY_LEAVE,
                Permission.VIEW_ATTENDANCE,
                Permission.MARK_ATTENDANCE,
                Permission.VIEW_HOLIDAY,
                Permission.APPLY_WFH,
                Permission.VIEW_PAYROLL,
                Permission.VIEW_PERFORMANCE,
                Permission.GIVE_FEEDBACK));

        return perm;
    }
}