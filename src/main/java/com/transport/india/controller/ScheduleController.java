package com.transport.india.controller;

import com.transport.india.dto.ScheduleDto;
import com.transport.india.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping("/route/{routeId}")
    public ResponseEntity<Page<ScheduleDto>> getScheduleByRoute(
            @PathVariable Long routeId,
            @PageableDefault(size = 100) Pageable pageable) {
        return ResponseEntity.ok(scheduleService.getScheduleByRoute(routeId, pageable));
    }

    @GetMapping("/stop/{stopId}")
    public ResponseEntity<Page<ScheduleDto>> getScheduleByStop(
            @PathVariable Long stopId,
            @PageableDefault(size = 100) Pageable pageable) {
        return ResponseEntity.ok(scheduleService.getScheduleByStop(stopId, pageable));
    }
}
