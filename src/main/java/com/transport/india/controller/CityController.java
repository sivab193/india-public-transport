package com.transport.india.controller;

import com.transport.india.dto.CityDto;
import com.transport.india.service.TransportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {

    private final TransportService transportService;

    @GetMapping
    public ResponseEntity<List<CityDto>> getCities() {
        return ResponseEntity.ok(transportService.getAllCities());
    }
}
