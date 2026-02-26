package com.transport.india.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduleDto {
    private Long stopTimeId;
    private String stopName;
    private String routeShortName;
    private String tripHeadsign;
    private Integer arrivalTime;
    private Integer departureTime;
    private Integer stopSequence;
    private String arrivalFormatted; // HH:MM:SS
    private String departureFormatted;

    /**
     * Convert seconds-from-midnight to HH:MM:SS string.
     */
    public static String formatTime(Integer seconds) {
        if (seconds == null)
            return null;
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }
}
