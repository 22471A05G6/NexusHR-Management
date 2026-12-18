package com.hr_management.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.FeedbackRequest;
import com.hr_management.DTO.FeedbackSummary;
import com.hr_management.DTO.GoalCompletionRequest;
import com.hr_management.DTO.GoalInput;
import com.hr_management.DTO.GoalRating;
import com.hr_management.DTO.GoalResponse;
import com.hr_management.DTO.GoalSetRequest;
import com.hr_management.DTO.PageResponse;
import com.hr_management.DTO.RatingsRequest;
import com.hr_management.DTO.ReviewResponse;
import com.hr_management.DTO.ScorecardResponse;
import com.hr_management.DTO.TrendPoint;
import com.hr_management.ENUM.ReviewStatus;
import com.hr_management.ENUM.Role;
import com.hr_management.Entity.Employee;
import com.hr_management.Entity.Feedback;
import com.hr_management.Entity.PerformanceReview;
import com.hr_management.Entity.ReviewGoal;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.FeedbackRepository;
import com.hr_management.Repository.PerformanceReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class PerformanceService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final BigDecimal TREND_STEP = new BigDecimal("0.10");

    private final PerformanceReviewRepository reviewRepo;
    private final FeedbackRepository feedbackRepo;
    private final EmployeeRepository employeeRepo;
    private final NotificationService notificationService;

    public ReviewResponse createGoalSet(GoalSetRequest req, String reviewerEmail) {
        Employee employee = employeeById(req.employeeId());
        ensureNotSelf(employee, reviewerEmail);

        if (reviewRepo.existsByEmployee_IdAndPeriod(employee.getId(), req.period())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A goal set already exists for this employee and period");
        }

        // The portal rule: the weights must total exactly 100, otherwise nothing is saved.
        int total = req.goals().stream().mapToInt(GoalInput::weight).sum();
        if (total != 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Goal weights must total exactly 100% (currently " + total + "%)");
        }

        long rated = req.goals().stream().filter(g -> g.rating() != null).count();
        if (rated > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Goal ratings are provided by HR after the employee submits their work");
        }

        PerformanceReview review = PerformanceReview.builder()
                .employee(employee)
                .period(req.period())
                .status(ReviewStatus.GOALS_SET)
                .summary(req.summary())
                .reviewedBy(reviewerEmail)
                .createdAt(LocalDateTime.now(ZONE))
                .build();
        for (GoalInput g : req.goals()) {
            review.getGoals().add(ReviewGoal.builder()
                    .review(review)
                    .title(g.title())
                    .weight(g.weight())
                    .rating(g.rating())
                    .build());
        }
        PerformanceReview saved = reviewRepo.save(review);
        notificationService.notifyEmail(employee.getUserAuth().getUserEmail(),
                "New performance goals assigned", "A new goal set was assigned for " + req.period() + ".",
                "GOALS_ASSIGNED", "/performance");
        return toResponse(saved);
    }

    public ReviewResponse submitCompletion(Long id, String employeeEmail, GoalCompletionRequest req) {
        PerformanceReview review = getReview(id);
        if (!isOwner(review.getEmployee(), employeeEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only submit completion for your own goals");
        }
        if (review.getStatus() != ReviewStatus.GOALS_SET) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This goal set is already completed");
        }
        if (review.getSubmittedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This goal set has already been submitted for review");
        }

        review.setCompletionNotes(req.completionNotes().trim());
        review.setSubmittedAt(LocalDateTime.now(ZONE));
        PerformanceReview saved = reviewRepo.save(review);
        List<Role> approvers = review.getEmployee().getUserAuth().getRole() == Role.HR
                ? List.of(Role.ADMIN)
                : List.of(Role.HR, Role.ADMIN);
        notificationService.notifyRoles(approvers, employeeEmail,
                "Goal completion submitted",
                review.getEmployee().getFirstName() + " " + review.getEmployee().getLastName()
                        + " submitted goals for " + review.getPeriod() + " review.",
                "GOAL_SUBMISSION", "/performance");
        return toResponse(saved);
    }

    public ReviewResponse rate(Long id, RatingsRequest req, String reviewerEmail) {
        PerformanceReview review = getReview(id);
        ensureNotSelf(review.getEmployee(), reviewerEmail);
        if (review.getStatus() != ReviewStatus.GOALS_SET) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This review is already completed");
        }
        if (review.getSubmittedAt() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The employee must submit this goal set before it can be reviewed");
        }

        Map<Long, Integer> byGoal = new HashMap<>();
        for (GoalRating r : req.ratings()) {
            if (byGoal.put(r.goalId(), r.rating()) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Goal " + r.goalId() + " is rated more than once");
            }
        }
        Set<Long> goalIds = review.getGoals().stream().map(ReviewGoal::getId).collect(Collectors.toSet());
        if (!goalIds.equals(byGoal.keySet())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Provide exactly one rating for each of the " + goalIds.size() + " goals");
        }

        review.getGoals().forEach(g -> g.setRating(byGoal.get(g.getId())));
        if (req.summary() != null) {
            review.setSummary(req.summary());
        }
        review.setReviewedBy(reviewerEmail);
        complete(review);
        PerformanceReview saved = reviewRepo.save(review);
        notificationService.notifyEmail(review.getEmployee().getUserAuth().getUserEmail(),
                "Performance review completed",
                "Your goals for " + review.getPeriod() + " have been reviewed.",
                "GOAL_REVIEW", "/performance");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> list(Long employeeId, String period, int page, int size) {
        PageRequest pr = pageable(page, size);
        Page<PerformanceReview> result;
        if (employeeId != null && period != null) {
            result = reviewRepo.findByEmployee_IdAndPeriod(employeeId, period, pr);
        } else if (employeeId != null) {
            result = reviewRepo.findByEmployee_Id(employeeId, pr);
        } else if (period != null) {
            result = reviewRepo.findByPeriod(period, pr);
        } else {
            result = reviewRepo.findAll(pr);
        }
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> mine(String email, int page, int size) {
        Employee e = employeeOf(email);
        return toPage(reviewRepo.findByEmployee_Id(e.getId(), pageable(page, size)));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> submissions(String reviewerEmail, int page, int size) {
        PageRequest request = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "submittedAt"));
        return toPage(reviewRepo.findSubmissionsForReviewer(ReviewStatus.GOALS_SET, reviewerEmail, request));
    }

    @Transactional(readOnly = true)
    public ReviewResponse get(Long id, String email, boolean manager) {
        PerformanceReview r = getReview(id);
        if (!manager && !isOwner(r.getEmployee(), email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own reviews");
        }
        return toResponse(r);
    }

    @Transactional(readOnly = true)
    public ScorecardResponse scorecard(Long employeeId, String email, boolean manager) {
        Employee e = employeeById(employeeId);
        if (!manager && !isOwner(e, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own scorecard");
        }

        List<PerformanceReview> done = reviewRepo
                .findByEmployee_IdAndStatusOrderByPeriodAsc(employeeId, ReviewStatus.COMPLETED);
        Map<String, Double> feedbackAvg = feedbackAverages(employeeId);

        List<TrendPoint> history = done.stream()
                .map(r -> new TrendPoint(r.getPeriod(), r.getFinalScore(), feedbackAvg.get(r.getPeriod())))
                .toList();

        PerformanceReview latest = done.isEmpty() ? null : done.get(done.size() - 1);
        BigDecimal average = done.isEmpty() ? null : done.stream()
                .map(PerformanceReview::getFinalScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(done.size()), 2, RoundingMode.HALF_UP);

        String trend = "INSUFFICIENT_DATA";
        if (done.size() >= 2) {
            BigDecimal diff = latest.getFinalScore().subtract(done.get(done.size() - 2).getFinalScore());
            if (diff.compareTo(TREND_STEP) >= 0) {
                trend = "IMPROVING";
            } else if (diff.compareTo(TREND_STEP.negate()) <= 0) {
                trend = "DECLINING";
            } else {
                trend = "STABLE";
            }
        }

        return new ScorecardResponse(e.getId(), e.getFirstName() + " " + e.getLastName(),
                latest == null ? null : latest.getPeriod(),
                latest == null ? null : latest.getFinalScore(),
                average, done.size(), trend, history);
    }

    public void giveFeedback(String giverEmail, FeedbackRequest req) {
        Employee giver = employeeOf(giverEmail);
        Employee subject = employeeById(req.employeeId());
        if (giver.getId().equals(subject.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot give feedback to yourself");
        }
        if (feedbackRepo.existsByEmployee_IdAndGiverEmailAndPeriod(subject.getId(), giverEmail, req.period())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have already given feedback to this employee for " + req.period());
        }
        feedbackRepo.save(Feedback.builder()
                .employee(subject)
                .giverEmail(giverEmail)
                .period(req.period())
                .rating(req.rating())
                .comment(req.comment())
                .createdAt(LocalDateTime.now(ZONE))
                .build());
    }

    // Feedback is anonymous: the giver's email is never returned.
    @Transactional(readOnly = true)
    public List<FeedbackSummary> feedback(Long employeeId, String email, boolean manager) {
        Employee e = employeeById(employeeId);
        if (!manager && !isOwner(e, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own feedback");
        }
        Map<String, List<Feedback>> byPeriod = feedbackRepo
                .findByEmployee_IdOrderByPeriodAscCreatedAtAsc(employeeId).stream()
                .collect(Collectors.groupingBy(Feedback::getPeriod, LinkedHashMap::new, Collectors.toList()));

        return byPeriod.entrySet().stream().map(en -> {
            List<Feedback> list = en.getValue();
            double avg = list.stream().mapToInt(Feedback::getRating).average().orElse(0);
            List<String> comments = list.stream().map(Feedback::getComment)
                    .filter(c -> c != null && !c.isBlank()).toList();
            return new FeedbackSummary(en.getKey(), round2(avg), list.size(), comments);
        }).toList();
    }

    private Map<String, Double> feedbackAverages(Long employeeId) {
        return feedbackRepo.findByEmployee_IdOrderByPeriodAscCreatedAtAsc(employeeId).stream()
                .collect(Collectors.groupingBy(Feedback::getPeriod,
                        Collectors.collectingAndThen(Collectors.averagingInt(Feedback::getRating),
                                this::round2)));
    }

    // Weighted average: sum(weight x rating) / 100
    private void complete(PerformanceReview review) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ReviewGoal g : review.getGoals()) {
            sum = sum.add(BigDecimal.valueOf(g.getWeight()).multiply(BigDecimal.valueOf(g.getRating())));
        }
        review.setFinalScore(sum.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        review.setStatus(ReviewStatus.COMPLETED);
        review.setCompletedAt(LocalDateTime.now(ZONE));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private void ensureNotSelf(Employee employee, String email) {
        if (isOwner(employee, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You cannot create or rate your own review");
        }
    }

    private boolean isOwner(Employee employee, String email) {
        return employee.getUserAuth().getUserEmail().equalsIgnoreCase(email);
    }

    private PageRequest pageable(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "id"));
    }

    private Employee employeeById(Long id) {
        return employeeRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private Employee employeeOf(String email) {
        return employeeRepo.findByUserAuth_UserEmail(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No employee profile is linked to this account"));
    }

    private PerformanceReview getReview(Long id) {
        return reviewRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
    }

    private PageResponse<ReviewResponse> toPage(Page<PerformanceReview> p) {
        return new PageResponse<>(
                p.getContent().stream().map(this::toResponse).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private ReviewResponse toResponse(PerformanceReview r) {
        Employee e = r.getEmployee();
        List<GoalResponse> goals = r.getGoals().stream()
                .map(g -> new GoalResponse(g.getId(), g.getTitle(), g.getWeight(), g.getRating()))
                .toList();
        return new ReviewResponse(r.getId(), e.getId(), e.getFirstName() + " " + e.getLastName(),
                r.getPeriod(), r.getStatus().name(), r.getFinalScore(), r.getSummary(), goals,
                r.getReviewedBy(), r.getCreatedAt(), r.getCompletedAt(),
                r.getCompletionNotes(), r.getSubmittedAt());
    }
}