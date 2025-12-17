package kz.rssession.commons.dto.notification;

import kz.rssession.commons.enums.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class WebSocketNotificationDto {

    private NotificationType type;
    private UUID targetId;
    private String message;
    private LocalDateTime createdAt;
}
