package com.transport.india.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRequest {

    @NotBlank(message = "Username is required")
    private String username;

    private String telegramChatId;
    private String discordWebhookUrl;
    private Integer quietStart;
    private Integer quietEnd;
}
