package kz.rssession.notificationservice.listener;

import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import static kz.rssession.commons.messaging.NotificationMQ.QUEUE;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = QUEUE)
    public void handle(NotificationEvent event) {
        notificationService.process(event);
    }
}