package kz.rssession.notificationservice.sender;

import kz.rssession.commons.dto.notification.WebSocketNotificationDto;
import kz.rssession.commons.dto.user.UserResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketSender implements MessageSender {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void send(UserResponseDto user, String message) {

        // Use /topic for dynamic paths - SimpleBroker handles topics better
        String destination = "/topic/notifications-" + user.getId().toString();
        
        log.debug(
                "Preparing WebSocket notification. userId={}, destination={}",
                user.getId(),
                destination
        );

        WebSocketNotificationDto dto = WebSocketNotificationDto.builder()
                .message(message)
                .createdAt(LocalDateTime.now())
                .build();

        try {
            log.info(
                    "Attempting to send WebSocket notification. userId={}, destination={}, message='{}'",
                    user.getId(),
                    destination,
                    message
            );
            
            messagingTemplate.convertAndSend(destination, dto);
            
            log.info(
                    "✓ WebSocket notification sent successfully. userId={}, destination={}, message='{}'",
                    user.getId(),
                    destination,
                    message
            );
        } catch (Exception e) {
            log.error(
                    "✗ Failed to send WebSocket notification. userId={}, destination={}, error={}",
                    user.getId(),
                    destination,
                    e.getMessage(),
                    e
            );
            throw new RuntimeException("Failed to send WebSocket notification", e);
        }
    }
}