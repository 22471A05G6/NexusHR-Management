package com.hr_management.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.hr_management.DTO.FeedbackRequest;
import com.hr_management.DTO.FeedbackSummary;
import com.hr_management.DTO.EmployeeDirectoryItem;
import com.hr_management.DTO.GoalCompletionRequest;
import com.hr_management.DTO.GoalSetRequest;
import com.hr_management.DTO.PageResponse;
import com.hr_management.DTO.RatingsRequest;
import com.hr_management.DTO.ReviewResponse;
import com.hr_management.DTO.ScorecardResponse;
import com.hr_management.Service.EmployeeService;
import com.hr_management.Service.PerformanceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/performance")
@RequiredArgsConstructor
public class PerformanceController {

    private final PerformanceService service;
    private final EmployeeService employeeService;

    @PostMapping("/goal-sets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MANAGE_PERFORMANCE')")
    public ReviewResponse create(@Valid @RequestBody GoalSetRequest req, Authentication auth) {
        return service.createGoalSet(req, auth.getName());
    }

    @PutMapping("/goal-sets/{id}/ratings")
    @PreAuthorize("hasAuthority('MANAGE_PERFORMANCE')")
    public ReviewResponse rate(@PathVariable Long id, @Valid @RequestBody RatingsRequest req,
                               Authentication auth) {
        return service.rate(id, req, auth.getName());
    }

    @PutMapping("/goal-sets/{id}/submit")
    @PreAuthorize("hasAuthority('VIEW_PERFORMANCE')")
    public ReviewResponse submitCompletion(@PathVariable Long id,
                                           @Valid @RequestBody GoalCompletionRequest req,
                                           Authentication auth) {
        return service.submitCompletion(id, auth.getName(), req);
    }

    @GetMapping("/goal-sets")
    @PreAuthorize("hasAuthority('MANAGE_PERFORMANCE')")
    public PageResponse<ReviewResponse> list(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.list(employeeId, period, page, size);
    }

    @GetMapping("/goal-sets/submissions")
    @PreAuthorize("hasAuthority('MANAGE_PERFORMANCE')")
    public PageResponse<ReviewResponse> submissions(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.submissions(auth.getName(), page, size);
    }

    @GetMapping("/goal-sets/me")
    @PreAuthorize("hasAuthority('VIEW_PERFORMANCE')")
    public PageResponse<ReviewResponse> mine(Authentication auth,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return service.mine(auth.getName(), page, size);
    }

    @GetMapping("/goal-sets/{id}")
    @PreAuthorize("hasAuthority('VIEW_PERFORMANCE')")
    public ReviewResponse get(@PathVariable Long id, Authentication auth) {
        return service.get(id, auth.getName(), isManager(auth));
    }

    @GetMapping("/scorecard/{employeeId}")
    @PreAuthorize("hasAuthority('VIEW_PERFORMANCE')")
    public ScorecardResponse scorecard(@PathVariable Long employeeId, Authentication auth) {
        return service.scorecard(employeeId, auth.getName(), isManager(auth));
    }

    @PostMapping("/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('GIVE_FEEDBACK')")
    public void feedback(@Valid @RequestBody FeedbackRequest req, Authentication auth) {
        service.giveFeedback(auth.getName(), req);
    }

    @GetMapping("/feedback/recipients")
    @PreAuthorize("hasAuthority('GIVE_FEEDBACK')")
    public PageResponse<EmployeeDirectoryItem> feedbackRecipients(
            Authentication auth,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return employeeService.feedbackRecipients(auth.getName(), search, page, size);
    }

    @GetMapping("/feedback/{employeeId}")
    @PreAuthorize("hasAuthority('VIEW_PERFORMANCE')")
    public List<FeedbackSummary> feedbackSummary(@PathVariable Long employeeId, Authentication auth) {
        return service.feedback(employeeId, auth.getName(), isManager(auth));
    }

    private boolean isManager(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("MANAGE_PERFORMANCE"));
    }
}