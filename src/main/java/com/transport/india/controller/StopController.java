package com.transport.india.controller;

import com.transport.india.dto.StopDto;
import com.transport.india.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stops")
@RequiredArgsConstructor
public class StopController {

    private final ScheduleService scheduleService;

    @GetMapping
    public ResponseEntity<Page<StopDto>> getStops(
            @RequestParam("city") String city,
            @PageableDefault(size = 50) Pageable pageable) {
        return ResponseEntity.ok(scheduleService.getStopsByCity(city, pageable));
    }
}
