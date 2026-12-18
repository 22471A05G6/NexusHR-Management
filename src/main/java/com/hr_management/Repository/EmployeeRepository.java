package com.hr_management.Repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.Entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Page<Employee> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUserAuth_UserEmailContainingIgnoreCase(
            String first, String last, String email, Pageable pageable);

    Optional<Employee> findByUserAuth_UserEmail(String email);

    Page<Employee> findByDepartment_Id(Long departmentId, Pageable pageable);

    @Query("""
            select e from Employee e
            where e.status = :status
              and e.id <> :excludeId
              and e.joiningDate <= :today
              and (:search = ''
                   or lower(e.firstName) like lower(concat('%', :search, '%'))
                   or lower(e.lastName) like lower(concat('%', :search, '%'))
                   or lower(e.department.name) like lower(concat('%', :search, '%')))
            """)
    Page<Employee> searchFeedbackRecipients(
            @Param("status") EmployeeStatus status,
            @Param("excludeId") Long excludeId,
            @Param("search") String search,
            @Param("today") LocalDate today,
            Pageable pageable);

    long countByStatus(EmployeeStatus status);

    long countByStatusAndJoiningDateLessThanEqual(EmployeeStatus status, LocalDate today);
}