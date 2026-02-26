package com.transport.india.repository;

import com.transport.india.model.StopTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StopTimeRepository extends JpaRepository<StopTime, Long> {

    /**
     * Schedule for a specific route: returns all stop_times for trips on this
     * route,
     * joined with stop name and trip headsign. Uses projection columns only.
     */
    @Query(value = """
            SELECT st.id AS stop_time_id,
                   s.stop_name,
                   r.route_short_name,
                   t.trip_headsign,
                   st.arrival_time,
                   st.departure_time,
                   st.stop_sequence
            FROM stop_times st
            JOIN trips t ON st.trip_id = t.id
            JOIN routes r ON t.route_id = r.id
            JOIN stops s ON st.stop_id = s.id
            WHERE r.id = :routeId
            ORDER BY t.id, st.stop_sequence
            """, nativeQuery = true)
    Page<Object[]> findScheduleByRouteId(@Param("routeId") Long routeId, Pageable pageable);

    /**
     * Schedule for a specific stop: returns all stop_times at this stop,
     * joined with route and trip info. Uses projection columns only.
     */
    @Query(value = """
            SELECT st.id AS stop_time_id,
                   s.stop_name,
                   r.route_short_name,
                   t.trip_headsign,
                   st.arrival_time,
                   st.departure_time,
                   st.stop_sequence
            FROM stop_times st
            JOIN trips t ON st.trip_id = t.id
            JOIN routes r ON t.route_id = r.id
            JOIN stops s ON st.stop_id = s.id
            WHERE st.stop_id = :stopId
            ORDER BY st.arrival_time
            """, nativeQuery = true)
    Page<Object[]> findScheduleByStopId(@Param("stopId") Long stopId, Pageable pageable);

    /**
     * Find upcoming departures for notification scheduler.
     * Returns stop_times within a time window at subscribed stops.
     */
    @Query(value = """
            SELECT st.id AS stop_time_id,
                   st.trip_id,
                   st.stop_id,
                   st.arrival_time,
                   sub.id AS subscription_id,
                   sub.user_id,
                   u.telegram_chat_id,
                   u.discord_webhook_url,
                   u.quiet_start,
                   u.quiet_end,
                   s.stop_name,
                   r.route_short_name,
                   t.trip_headsign
            FROM subscriptions sub
            JOIN users u ON sub.user_id = u.id
            JOIN stop_times st ON st.stop_id = sub.stop_id
            JOIN stops s ON st.stop_id = s.id
            JOIN trips t ON st.trip_id = t.id
            JOIN routes r ON t.route_id = r.id
            WHERE sub.active = TRUE
              AND u.active = TRUE
              AND st.arrival_time BETWEEN :windowStart AND :windowEnd
              AND (sub.route_id IS NULL OR sub.route_id = r.id)
              AND NOT EXISTS (
                  SELECT 1 FROM notification_log nl
                  WHERE nl.subscription_id = sub.id
                    AND nl.trip_id = st.trip_id
                    AND nl.stop_time_id = st.id
              )
            """, nativeQuery = true)
    List<Object[]> findUpcomingDepartures(
            @Param("windowStart") int windowStart,
            @Param("windowEnd") int windowEnd);
}
