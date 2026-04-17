package com.dimidev.marketplace.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationEmailService {

    public void sendEmailStub(String eventType, Object payload) {
        // ToDo отправка email
        log.info("notification stub: eventType={} payload={}", eventType, payload);
    }
}
