package com.openhcms.notification.service;

/**
 * Provider-independent interface allowing organizations to plug in Email/SMS providers optionally.
 */
public interface NotificationChannelProvider {
    String channel();
    boolean send(String recipient, String subject, String body);
}
