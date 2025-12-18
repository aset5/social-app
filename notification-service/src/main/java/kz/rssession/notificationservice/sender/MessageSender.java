package kz.rssession.notificationservice.sender;

import kz.rssession.commons.dto.user.UserResponseDto;

public interface MessageSender {
    void send(UserResponseDto user, String message);
}