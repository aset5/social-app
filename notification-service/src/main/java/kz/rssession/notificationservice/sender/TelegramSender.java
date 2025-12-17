package kz.rssession.notificationservice.sender;

import kz.rssession.commons.dto.user.UserResponseDto;
import org.springframework.stereotype.Component;

@Component
public class TelegramSender implements MessageSender {

    @Override
    public void send(UserResponseDto user, String message) {
        System.out.println("TELEGRAM → " + message);
    }
}