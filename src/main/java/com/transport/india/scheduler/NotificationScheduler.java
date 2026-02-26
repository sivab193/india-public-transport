package com.transport.india.scheduler;

import com.transport.india.model.NotificationLog;
import com.transport.india.notification.NotificationService;
import com.transport.india.repository.NotificationLogRepository;
import com.transport.india.repository.StopTimeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "notification.scheduler.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final StopTimeRepository stopTimeRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final NotificationService notificationService;

    @Value("${notification.scheduler.window-minutes:5}")
    private int windowMinutes;

    /**
     * Runs every 60 seconds. Finds upcoming departures within the notification
     * window
     * and sends alerts via Telegram/Discord, skipping quiet hours and duplicates.
     */
    @Scheduled(fixedRate = 60_000)
    public void checkAndNotify() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
        int currentSeconds = now.toLocalTime().toSecondOfDay();
        int windowEnd = currentSeconds + (windowMinutes * 60);

        log.debug("Notification check: current={}, window=[{}, {}]",
                currentSeconds, currentSeconds, windowEnd);

        List<Object[]> upcoming = stopTimeRepository.findUpcomingDepartures(currentSeconds, windowEnd);

        if (upcoming.isEmpty()) {
            log.debug("No upcoming departures to notify");
            return;
        }

        log.info("Found {} upcoming departure notifications to process", upcoming.size());

        for (Object[] row : upcoming) {
            processNotification(row, currentSeconds);
        }
    }

    private void processNotification(Object[] row, int currentSeconds) {
        Long stopTimeId = ((Number) row[0]).longValue();
        Long tripId = ((Number) row[1]).longValue();
        Long stopId = ((Number) row[2]).longValue();
        Integer arrivalTime = ((Number) row[3]).intValue();
        Long subscriptionId = ((Number) row[4]).longValue();
        Long userId = ((Number) row[5]).longValue();
        String telegramChatId = (String) row[6];
        String discordWebhookUrl = (String) row[7];
        Integer quietStart = row[8] != null ? ((Number) row[8]).intValue() : null;
        Integer quietEnd = row[9] != null ? ((Number) row[9]).intValue() : null;
        String stopName = (String) row[10];
        String routeShortName = (String) row[11];
        String tripHeadsign = (String) row[12];

        // Check quiet hours
        if (isQuietHours(currentSeconds, quietStart, quietEnd)) {
            log.debug("Skipping notification for user {} - quiet hours", userId);
            return;
        }

        boolean sent = false;
        String channel = null;

        // Try Telegram first
        if (telegramChatId != null && !telegramChatId.isBlank()) {
            sent = notificationService.sendTelegram(
                    telegramChatId, stopName, routeShortName, tripHeadsign, arrivalTime);
            channel = "telegram";
        }

        // Try Discord
        if (discordWebhookUrl != null && !discordWebhookUrl.isBlank()) {
            boolean discordSent = notificationService.sendDiscord(
                    discordWebhookUrl, stopName, routeShortName, tripHeadsign, arrivalTime);
            if (!sent) {
                sent = discordSent;
                channel = "discord";
            } else {
                // Log Discord separately if both channels used
                logNotification(subscriptionId, tripId, stopTimeId, "discord", discordSent, null);
            }
        }

        if (channel != null) {
            logNotification(subscriptionId, tripId, stopTimeId, channel, sent, null);
        }
    }

    /**
     * Check if current time falls within quiet hours.
     * Handles overnight ranges (e.g. 22:00 to 07:00).
     */
    private boolean isQuietHours(int currentSeconds, Integer quietStart, Integer quietEnd) {
        if (quietStart == null || quietEnd == null)
            return false;

        if (quietStart > quietEnd) {
            // Overnight: e.g. 22:00 (79200) to 07:00 (25200)
            return currentSeconds >= quietStart || currentSeconds <= quietEnd;
        } else {
            return currentSeconds >= quietStart && currentSeconds <= quietEnd;
        }
    }

    private void logNotification(Long subscriptionId, Long tripId, Long stopTimeId,
            String channel, boolean success, String error) {
        NotificationLog logEntry = NotificationLog.builder()
                .subscriptionId(subscriptionId)
                .tripId(tripId)
                .stopTimeId(stopTimeId)
                .channel(channel)
                .success(success)
                .errorMessage(error)
                .build();
        notificationLogRepository.save(logEntry);
    }
}
