package com.transport.india.notification;

import com.transport.india.dto.ScheduleDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
@Slf4j
public class NotificationService {

    private final RestTemplate restTemplate;
    private final String telegramBotToken;
    private final String telegramApiUrl;

    public NotificationService(
            @Value("${notification.telegram.bot-token:}") String telegramBotToken,
            @Value("${notification.telegram.api-url:https://api.telegram.org}") String telegramApiUrl) {
        this.restTemplate = new RestTemplate();
        this.telegramBotToken = telegramBotToken;
        this.telegramApiUrl = telegramApiUrl;
    }

    /**
     * Send a Telegram notification to a chat.
     */
    public boolean sendTelegram(String chatId, String stopName, String routeName,
            String headsign, Integer arrivalTime) {
        if (telegramBotToken == null || telegramBotToken.isBlank()) {
            log.warn("Telegram bot token not configured, skipping notification");
            return false;
        }

        String message = formatMessage(stopName, routeName, headsign, arrivalTime);

        String url = String.format("%s/bot%s/sendMessage", telegramApiUrl, telegramBotToken);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of(
                    "chat_id", chatId,
                    "text", message,
                    "parse_mode", "Markdown");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Telegram notification sent to chat {}", chatId);
                return true;
            } else {
                log.error("Telegram API returned {}: {}", response.getStatusCode(), response.getBody());
                return false;
            }
        } catch (Exception e) {
            log.error("Failed to send Telegram notification to chat {}: {}", chatId, e.getMessage());
            return false;
        }
    }

    /**
     * Send a Discord notification via webhook.
     */
    public boolean sendDiscord(String webhookUrl, String stopName, String routeName,
            String headsign, Integer arrivalTime) {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            log.warn("Discord webhook URL not provided, skipping notification");
            return false;
        }

        String message = formatMessage(stopName, routeName, headsign, arrivalTime);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of(
                    "content", message);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(webhookUrl, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Discord notification sent via webhook");
                return true;
            } else {
                log.error("Discord webhook returned {}: {}", response.getStatusCode(), response.getBody());
                return false;
            }
        } catch (Exception e) {
            log.error("Failed to send Discord notification: {}", e.getMessage());
            return false;
        }
    }

    private String formatMessage(String stopName, String routeName, String headsign, Integer arrivalTime) {
        String timeStr = ScheduleDto.formatTime(arrivalTime);
        return String.format(
                "🚌 *Upcoming Departure*\n\n" +
                        "📍 Stop: *%s*\n" +
                        "🛣 Route: *%s*\n" +
                        "➡️ Destination: %s\n" +
                        "⏰ Arrival: *%s*",
                stopName,
                routeName != null ? routeName : "N/A",
                headsign != null ? headsign : "N/A",
                timeStr != null ? timeStr : "N/A");
    }
}
