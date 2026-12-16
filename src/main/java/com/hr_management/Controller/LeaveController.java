package com.hr_management.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.hr_management.DTO.LeaveApplyRequest;
import com.hr_management.DTO.LeaveBalanceResponse;
import com.hr_management.DTO.LeaveResponse;
import com.hr_management.DTO.LeaveReviewRequest;
import com.hr_management.DTO.PageResponse;
import com.hr_management.ENUM.LeaveStatus;
import com.hr_management.Service.LeaveService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('APPLY_LEAVE')")
    public LeaveResponse apply(@Valid @RequestBody LeaveApplyRequest req, Authentication auth) {
        return service.apply(auth.getName(), req);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('APPLY_LEAVE')")
    public PageResponse<LeaveResponse> mine(
            Authentication auth,
            @RequestParam(required = false) LeaveStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.myLeaves(auth.getName(), status, page, size);
    }

    @GetMapping("/balance")
    @PreAuthorize("hasAuthority('APPLY_LEAVE')")
    public LeaveBalanceResponse balance(Authentication auth, @RequestParam(required = false) Integer year) {
        return service.balance(auth.getName(), year);
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('APPLY_LEAVE')")
    public LeaveResponse cancel(@PathVariable Long id, Authentication auth) {
        return service.cancel(id, auth.getName());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('APPROVE_LEAVE')")
    public PageResponse<LeaveResponse> all(
            @RequestParam(required = false) LeaveStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.allLeaves(status, page, size);
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('APPROVE_LEAVE')")
    public LeaveResponse approve(@PathVariable Long id, Authentication auth,
                                 @Valid @RequestBody(required = false) LeaveReviewRequest body) {
        return service.review(id, auth.getName(), true, body == null ? null : body.comment());
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('APPROVE_LEAVE')")
    public LeaveResponse reject(@PathVariable Long id, Authentication auth,
                                @Valid @RequestBody(required = false) LeaveReviewRequest body) {
        return service.review(id, auth.getName(), false, body == null ? null : body.comment());
    }
}