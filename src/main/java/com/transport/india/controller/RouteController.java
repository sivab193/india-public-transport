package com.transport.india.controller;

import com.transport.india.dto.RouteDto;
import com.transport.india.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private final ScheduleService scheduleService;

    @GetMapping
    public ResponseEntity<Page<RouteDto>> getRoutes(
            @RequestParam("city") String city,
            @PageableDefault(size = 50) Pageable pageable) {
        return ResponseEntity.ok(scheduleService.getRoutesByCity(city, pageable));
    }
}
