package com.transport.india.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "telegram_chat_id", length = 50)
    private String telegramChatId;

    @Column(name = "discord_webhook_url")
    private String discordWebhookUrl;

    @Column(name = "quiet_start")
    @Builder.Default
    private Integer quietStart = 79200; // 22:00

    @Column(name = "quiet_end")
    @Builder.Default
    private Integer quietEnd = 25200; // 07:00

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
