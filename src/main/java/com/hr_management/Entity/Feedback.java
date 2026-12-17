package com.hr_management.Entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "feedback",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_feedback_subject_giver_period",
                columnNames = {"employee_id", "giver_email", "period"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(name = "giver_email", nullable = false)
    private String giverEmail;

    @Column(nullable = false, length = 20)
    private String period;

    @Column(nullable = false)
    private int rating;

    @Column(name = "feedback_text", length = 500)
    private String comment;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}