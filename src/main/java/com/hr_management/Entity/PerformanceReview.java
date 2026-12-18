package com.hr_management.Entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.hr_management.ENUM.ReviewStatus;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "performance_reviews",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_review_employee_period",
                columnNames = {"employee_id", "period"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(nullable = false, length = 20)
    private String period;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewStatus status;

    @Column(precision = 4, scale = 2)
    private BigDecimal finalScore;

    @Column(length = 500)
    private String summary;

    @Column(length = 2000)
    private String completionNotes;

    @Column(nullable = false)
    private String reviewedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime submittedAt;

    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<ReviewGoal> goals = new ArrayList<>();
}