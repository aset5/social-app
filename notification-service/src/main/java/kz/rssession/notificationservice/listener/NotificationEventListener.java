package kz.rssession.notificationservice.listener;

import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = "notification.queue")
    public void handle(NotificationEvent event) {
        notificationService.process(event);
    }
}