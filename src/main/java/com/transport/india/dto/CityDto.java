package com.transport.india.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CityDto {
    private Long id;
    private String cityName;
    private String agencyName;
    private String timezone;
}
