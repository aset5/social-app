package kz.rssession.notificationservice.service;

import kz.rssession.commons.client.UserClient;
import kz.rssession.commons.dto.user.UserResponseDto;
import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.notificationservice.sender.MessageSender;
import kz.rssession.notificationservice.sender.MessageSenderFactory;
import kz.rssession.notificationservice.sender.WebSocketSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final UserClient userClient;
    private final MessageSenderFactory senderFactory;
    private final WebSocketSender webSocketSender;

    @Override
    public void process(NotificationEvent event) {

        UserResponseDto user =
                userClient.getUserById(event.getRecipientUserId());

        String message = buildMessage(event);

        webSocketSender.send(user, message);

        MessageSender secondarySender =
                senderFactory.getSecondarySender(user.getPreferredContact());

        if (secondarySender != null) {
            secondarySender.send(user, message);
        }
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