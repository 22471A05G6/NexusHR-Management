package com.hr_management.Controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hr_management.DTO.WorkforceInsightsResponse;
import com.hr_management.Service.WorkforceInsightsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class WorkforceInsightsController {

    private final WorkforceInsightsService service;

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('VIEW_ANALYTICS')")
    public WorkforceInsightsResponse summary() {
        return service.summary();
    }
}
