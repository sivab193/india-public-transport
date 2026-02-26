package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "trips")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transport_id", nullable = false)
    private Long transportId;

    @Column(name = "route_id", nullable = false)
    private Long routeId;

    @Column(name = "calendar_id")
    private Long calendarId;

    @Column(name = "gtfs_trip_id", nullable = false, length = 100)
    private String gtfsTripId;

    @Column(name = "trip_headsign", length = 300)
    private String tripHeadsign;

    @Column(name = "direction_id")
    private Short directionId;
}
