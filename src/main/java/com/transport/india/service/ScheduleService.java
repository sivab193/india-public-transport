package com.transport.india.service;

import com.transport.india.dto.RouteDto;
import com.transport.india.dto.ScheduleDto;
import com.transport.india.dto.StopDto;
import com.transport.india.model.Route;
import com.transport.india.model.Stop;
import com.transport.india.model.Transport;
import com.transport.india.repository.RouteRepository;
import com.transport.india.repository.StopRepository;
import com.transport.india.repository.StopTimeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleService {

    private final TransportService transportService;
    private final RouteRepository routeRepository;
    private final StopRepository stopRepository;
    private final StopTimeRepository stopTimeRepository;

    public Page<RouteDto> getRoutesByCity(String cityName, Pageable pageable) {
        Transport transport = transportService.getCityByName(cityName);
        return routeRepository.findByTransportId(transport.getId(), pageable)
                .map(this::toRouteDto);
    }

    public Page<StopDto> getStopsByCity(String cityName, Pageable pageable) {
        Transport transport = transportService.getCityByName(cityName);
        return stopRepository.findByTransportId(transport.getId(), pageable)
                .map(this::toStopDto);
    }

    public Page<ScheduleDto> getScheduleByRoute(Long routeId, Pageable pageable) {
        return stopTimeRepository.findScheduleByRouteId(routeId, pageable)
                .map(this::toScheduleDto);
    }

    public Page<ScheduleDto> getScheduleByStop(Long stopId, Pageable pageable) {
        return stopTimeRepository.findScheduleByStopId(stopId, pageable)
                .map(this::toScheduleDto);
    }

    private RouteDto toRouteDto(Route r) {
        return RouteDto.builder()
                .id(r.getId())
                .routeShortName(r.getRouteShortName())
                .routeLongName(r.getRouteLongName())
                .routeType(r.getRouteType())
                .routeColor(r.getRouteColor())
                .build();
    }

    private StopDto toStopDto(Stop s) {
        return StopDto.builder()
                .id(s.getId())
                .stopName(s.getStopName())
                .stopLat(s.getStopLat())
                .stopLon(s.getStopLon())
                .build();
    }

    private ScheduleDto toScheduleDto(Object[] row) {
        Integer arrival = row[4] != null ? ((Number) row[4]).intValue() : null;
        Integer departure = row[5] != null ? ((Number) row[5]).intValue() : null;

        return ScheduleDto.builder()
                .stopTimeId(((Number) row[0]).longValue())
                .stopName((String) row[1])
                .routeShortName((String) row[2])
                .tripHeadsign((String) row[3])
                .arrivalTime(arrival)
                .departureTime(departure)
                .stopSequence(row[6] != null ? ((Number) row[6]).intValue() : null)
                .arrivalFormatted(ScheduleDto.formatTime(arrival))
                .departureFormatted(ScheduleDto.formatTime(departure))
                .build();
    }
}
