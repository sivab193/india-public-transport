package com.transport.india.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Stop ID is required")
    private Long stopId;

    private Long routeId;

    private Integer notifyMinutesBefore;
}
