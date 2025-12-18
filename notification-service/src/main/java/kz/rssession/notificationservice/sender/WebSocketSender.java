package kz.rssession.notificationservice.sender;

import kz.rssession.commons.dto.notification.WebSocketNotificationDto;
import kz.rssession.commons.dto.user.UserResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class WebSocketSender implements MessageSender {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void send(UserResponseDto user, String message) {

        WebSocketNotificationDto dto = WebSocketNotificationDto.builder()
                .message(message)
                .createdAt(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSendToUser(
                user.getId().toString(),
                "/queue/notifications",
                dto
        );
    }
}