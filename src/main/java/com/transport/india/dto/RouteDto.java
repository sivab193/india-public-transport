package com.transport.india.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteDto {
    private Long id;
    private String routeShortName;
    private String routeLongName;
    private Short routeType;
    private String routeColor;
}
