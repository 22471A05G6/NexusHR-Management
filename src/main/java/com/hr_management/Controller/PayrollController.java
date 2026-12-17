package com.hr_management.Controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.hr_management.DTO.PageResponse;
import com.hr_management.DTO.PayrollRunRequest;
import com.hr_management.DTO.PayrollRunResponse;
import com.hr_management.DTO.PayslipResponse;
import com.hr_management.Service.PayrollService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService service;

    @PostMapping("/run")
    @PreAuthorize("hasAuthority('RUN_PAYROLL')")
    public PayrollRunResponse run(@Valid @RequestBody PayrollRunRequest req, Authentication auth) {
        return service.run(req.year(), req.month(), auth.getName());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RUN_PAYROLL')")
    public PageResponse<PayslipResponse> list(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.list(year, month, page, size);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('VIEW_PAYROLL')")
    public PageResponse<PayslipResponse> mine(
            Authentication auth,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.mine(auth.getName(), year, page, size);
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('RUN_PAYROLL')")
    public ResponseEntity<String> export(@RequestParam(required = false) Integer year,
                                         @RequestParam(required = false) Integer month) {
        String csv = service.exportCsv(year, month);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("payroll-register.csv").build().toString())
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('VIEW_PAYROLL')")
    public PayslipResponse get(@PathVariable Long id, Authentication auth) {
        return service.get(id, auth.getName(), isPayrollAdmin(auth));
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAuthority('VIEW_PAYROLL')")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, Authentication auth) {
        byte[] bytes = service.pdf(id, auth.getName(), isPayrollAdmin(auth));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("payslip-" + id + ".pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }

    private boolean isPayrollAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("RUN_PAYROLL"));
    }
}