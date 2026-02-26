package com.transport.india.repository;

import com.transport.india.model.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    boolean existsBySubscriptionIdAndTripIdAndStopTimeId(
            Long subscriptionId, Long tripId, Long stopTimeId);
}
