package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stops")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transport_id", nullable = false)
    private Long transportId;

    @Column(name = "gtfs_stop_id", nullable = false, length = 100)
    private String gtfsStopId;

    @Column(name = "stop_name", nullable = false, length = 300)
    private String stopName;

    @Column(name = "stop_lat")
    private Double stopLat;

    @Column(name = "stop_lon")
    private Double stopLon;

    @Column(name = "location_type")
    @Builder.Default
    private Short locationType = 0;

    @Column(name = "parent_station", length = 100)
    private String parentStation;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
