package kz.rssession.postservice.client;

import kz.rssession.commons.event.NotificationEvent;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service", url = "${notification.service.url}")
public interface NotificationClient {

    @PostMapping("/internal/notifications")
    void send(@RequestBody NotificationEvent event);
}