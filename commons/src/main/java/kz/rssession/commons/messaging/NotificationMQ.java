package kz.rssession.commons.messaging;

public final class NotificationMQ {

    private NotificationMQ() {}

    public static final String EXCHANGE = "notification.exchange";
    public static final String ROUTING_KEY = "notification.event";
    public static final String QUEUE = "notification.queue";
}