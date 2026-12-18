package com.hr_management.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hr_management.ENUM.LeaveStatus;
import com.hr_management.ENUM.LeaveType;
import com.hr_management.Entity.LeaveRequest;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    Page<LeaveRequest> findByEmployee_Id(Long employeeId, Pageable pageable);

    Page<LeaveRequest> findByEmployee_IdAndStatus(Long employeeId, LeaveStatus status, Pageable pageable);

    Page<LeaveRequest> findByStatus(LeaveStatus status, Pageable pageable);

    long countByStatus(LeaveStatus status);

    @Query("""
            SELECT COALESCE(SUM(l.leaveDays), 0L) FROM LeaveRequest l
            WHERE l.employee.id = :employeeId AND l.leaveType = :type
              AND l.status IN :statuses
              AND l.startDate BETWEEN :from AND :to
            """)
    long sumDays(@Param("employeeId") Long employeeId,
                 @Param("type") LeaveType type,
                 @Param("statuses") Collection<LeaveStatus> statuses,
                 @Param("from") LocalDate from,
                 @Param("to") LocalDate to);

    @Query("""
            SELECT COUNT(l) FROM LeaveRequest l
            WHERE l.employee.id = :employeeId
              AND l.status IN :statuses
              AND l.startDate <= :end AND l.endDate >= :start
            """)
    long countOverlapping(@Param("employeeId") Long employeeId,
                          @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("start") LocalDate start,
                          @Param("end") LocalDate end);

    // New: approved leaves of one type that touch a given period (used by payroll)
    List<LeaveRequest> findByEmployee_IdAndLeaveTypeAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, LeaveType type, LeaveStatus status, LocalDate periodEnd, LocalDate periodStart);
}