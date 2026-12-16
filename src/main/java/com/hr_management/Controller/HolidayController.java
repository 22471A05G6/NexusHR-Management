package com.hr_management.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.hr_management.DTO.HolidayRequest;
import com.hr_management.DTO.HolidayResponse;
import com.hr_management.Service.HolidayService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/holidays")
@RequiredArgsConstructor
public class HolidayController {

    private final HolidayService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MANAGE_HOLIDAY')")
    public HolidayResponse create(@Valid @RequestBody HolidayRequest req) {
        return service.create(req);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('VIEW_HOLIDAY')")
    public List<HolidayResponse> list(@RequestParam(required = false) Integer year) {
        return service.list(year);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('MANAGE_HOLIDAY')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}