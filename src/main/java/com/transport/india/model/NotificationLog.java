package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subscription_id", nullable = false)
    private Long subscriptionId;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "stop_time_id", nullable = false)
    private Long stopTimeId;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(name = "sent_at", nullable = false)
    @Builder.Default
    private LocalDateTime sentAt = LocalDateTime.now();

    @Column(nullable = false)
    @Builder.Default
    private Boolean success = true;

    @Column(name = "error_message")
    private String errorMessage;
}
