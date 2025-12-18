package kz.rssession.notificationservice.service;

import kz.rssession.commons.client.UserClient;
import kz.rssession.commons.dto.user.UserResponseDto;
import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.notificationservice.sender.MessageSender;
import kz.rssession.notificationservice.sender.MessageSenderFactory;
import kz.rssession.notificationservice.sender.WebSocketSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final UserClient userClient;
    private final MessageSenderFactory senderFactory;
    private final WebSocketSender webSocketSender;

    @Override
    public void process(NotificationEvent event) {

        log.info(
                "Processing notification event. type={}, recipientUserId={}",
                event.getType(),
                event.getRecipientUserId()
        );

        UserResponseDto user =
                userClient.getUserById(event.getRecipientUserId());

        log.debug(
                "Recipient user loaded. userId={}, preferredContact={}",
                user.getId(),
                user.getPreferredContact()
        );

        String message = buildMessage(event);

        log.debug(
                "Notification message built. userId={}, message='{}'",
                user.getId(),
                message
        );

        log.info(
                "Sending WebSocket notification. userId={}",
                user.getId()
        );
        webSocketSender.send(user, message);

        MessageSender secondarySender =
                senderFactory.getSecondarySender(user.getPreferredContact());

        if (secondarySender != null) {
            log.info(
                    "Sending secondary notification. userId={}, channel={}",
                    user.getId(),
                    user.getPreferredContact()
            );
            secondarySender.send(user, message);
        } else {
            log.debug(
                    "No secondary sender configured. userId={}, preferredContact={}",
                    user.getId(),
                    user.getPreferredContact()
            );
        }

        log.info(
                "Notification processing finished. userId={}, type={}",
                user.getId(),
                event.getType()
        );
    }

    private String buildMessage(NotificationEvent event) {
        return switch (event.getType()) {
            case POST_LIKED -> "Ваш пост получил новый лайк";
            case COMMENT_LIKED -> "Ваш комментарий получил новый лайк";
            case COMMENT_ADDED -> "Новый комментарий к вашему посту";
            case NEW_FOLLOWER -> "У вас новый подписчик";
        };
    }
}