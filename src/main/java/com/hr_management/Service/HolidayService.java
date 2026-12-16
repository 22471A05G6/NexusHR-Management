package com.hr_management.Service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.HolidayRequest;
import com.hr_management.DTO.HolidayResponse;
import com.hr_management.Entity.Holiday;
import com.hr_management.Repository.HolidayRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class HolidayService {

    private final HolidayRepository repo;

    public HolidayResponse create(HolidayRequest req) {
        if (repo.existsByHolidayDate(req.date())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date");
        }
        Holiday saved = repo.save(Holiday.builder()
                .holidayDate(req.date())
                .name(req.name())
                .build());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<HolidayResponse> list(Integer year) {
        int y = (year != null) ? year : LocalDate.now().getYear();
        return repo.findByHolidayDateBetweenOrderByHolidayDate(
                LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31))
                .stream().map(this::toResponse).toList();
    }

    public void delete(Long id) {
        Holiday h = repo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found"));
        repo.delete(h);
    }

    private HolidayResponse toResponse(Holiday h) {
        return new HolidayResponse(h.getId(), h.getHolidayDate(), h.getName());
    }
}