package com.transport.india.service;

import com.transport.india.dto.CityDto;
import com.transport.india.model.Transport;
import com.transport.india.repository.TransportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransportService {

    private final TransportRepository transportRepository;

    public List<CityDto> getAllCities() {
        return transportRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public Transport getCityByName(String cityName) {
        return transportRepository.findByCityNameIgnoreCase(cityName)
                .orElseThrow(() -> new IllegalArgumentException("City not found: " + cityName));
    }

    private CityDto toDto(Transport t) {
        return CityDto.builder()
                .id(t.getId())
                .cityName(t.getCityName())
                .agencyName(t.getAgencyName())
                .timezone(t.getTimezone())
                .build();
    }
}
