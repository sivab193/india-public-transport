package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "routes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transport_id", nullable = false)
    private Long transportId;

    @Column(name = "gtfs_route_id", nullable = false, length = 100)
    private String gtfsRouteId;

    @Column(name = "route_short_name", length = 100)
    private String routeShortName;

    @Column(name = "route_long_name", length = 500)
    private String routeLongName;

    @Column(name = "route_type", nullable = false)
    @Builder.Default
    private Short routeType = 3;

    @Column(name = "route_color", length = 10)
    private String routeColor;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
