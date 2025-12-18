package kz.rssession.postservice.publisher;

import kz.rssession.commons.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import static kz.rssession.commons.messaging.NotificationMQ.EXCHANGE;
import static kz.rssession.commons.messaging.NotificationMQ.ROUTING_KEY;

@Component
@RequiredArgsConstructor
public class NotificationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(NotificationEvent event) {
        rabbitTemplate.convertAndSend(
                EXCHANGE,
                ROUTING_KEY,
                event
        );
    }
}