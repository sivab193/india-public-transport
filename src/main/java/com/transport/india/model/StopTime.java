package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "stop_times")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StopTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "stop_id", nullable = false)
    private Long stopId;

    @Column(name = "arrival_time", nullable = false)
    private Integer arrivalTime;

    @Column(name = "departure_time", nullable = false)
    private Integer departureTime;

    @Column(name = "stop_sequence", nullable = false)
    private Integer stopSequence;

    @Column(name = "pickup_type")
    @Builder.Default
    private Short pickupType = 0;

    @Column(name = "drop_off_type")
    @Builder.Default
    private Short dropOffType = 0;
}
