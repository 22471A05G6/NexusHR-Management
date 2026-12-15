package com.hr_management.Repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.Entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Page<Employee> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUserAuth_UserEmailContainingIgnoreCase(
            String first, String last, String email, Pageable pageable);

    Optional<Employee> findByUserAuth_UserEmail(String email);

    long countByStatus(EmployeeStatus status);
}