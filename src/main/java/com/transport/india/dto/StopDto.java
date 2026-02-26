package com.transport.india.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StopDto {
    private Long id;
    private String stopName;
    private Double stopLat;
    private Double stopLon;
}
