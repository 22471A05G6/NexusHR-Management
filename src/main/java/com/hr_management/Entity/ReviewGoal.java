package com.hr_management.Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_goals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id")
    private PerformanceReview review;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false)
    private int weight;

    private Integer rating;
}