package com.dimidev.marketplace.service.notification;

import com.dimidev.marketplace.event.AdCategoryChangedEvent;
import com.dimidev.marketplace.event.AdPriceChangedEvent;
import com.dimidev.marketplace.event.CommentReplyCreatedEvent;
import com.dimidev.marketplace.event.UserCreatedEvent;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Slf4j
public class NotificationEmailService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;
    private final String mailFrom;

    public NotificationEmailService(
            JavaMailSender mailSender,
            UserRepository userRepository,
            @Value("${spring.mail.username}") String mailFrom) {
        this.mailSender = mailSender;
        this.userRepository = userRepository;
        this.mailFrom = mailFrom;
    }

    public void sendNotificationEmail(String eventType, Object payload) {
        switch (eventType) {
            case "USER_CREATED" -> sendUserCreated((UserCreatedEvent) payload);
            case "COMMENT_REPLY_CREATED" -> sendCommentReply((CommentReplyCreatedEvent) payload);
            case "AD_PRICE_CHANGED" -> sendAdPriceChanged((AdPriceChangedEvent) payload);
            case "AD_CATEGORY_CHANGED" -> sendAdCategoryChanged((AdCategoryChangedEvent) payload);
            default -> log.warn("unknown notification event type: {}", eventType);
        }
    }

    private void sendUserCreated(UserCreatedEvent event) {
        if (!StringUtils.hasText(event.email())) {
            log.warn("USER_CREATED: empty email for userId={}", event.userId());
            return;
        }
        String subject = "Добро пожаловать в marketplace";
        String text = "Здравствуйте, " + event.firstName() + "!\n\nРегистрация в сервисе прошла успешно.";
        sendSimpleMessage(event.email(), subject, text);
    }

    private void sendCommentReply(CommentReplyCreatedEvent event) {
        userRepository.findById(event.parentAuthorId())
                .map(User::getEmail)
                .filter(StringUtils::hasText)
                .ifPresentOrElse(
                        email -> {
                            String subject = "Новый ответ на ваш комментарий";
                            String text = "К объявлению №" + event.adId() + " добавлен ответ:\n\n" + event.text();
                            sendSimpleMessage(email, subject, text);
                        },
                        () -> log.warn("COMMENT_REPLY_CREATED: no user/email for parentAuthorId={}", event.parentAuthorId()));
    }

    private void sendAdPriceChanged(AdPriceChangedEvent event) {
        if (event.recipientUserIds() == null || event.recipientUserIds().isEmpty()) {
            return;
        }
        String subject = "Изменилась цена избранного объявления";
        for (Long userId : event.recipientUserIds()) {
            userRepository.findById(userId)
                    .map(User::getEmail)
                    .filter(StringUtils::hasText)
                    .ifPresent(email -> {
                        String text = "Объявление №" + event.adId() + ": цена изменена с " + event.oldPrice() + " на "
                                + event.newPrice() + ".";
                        sendSimpleMessage(email, subject, text);
                    });
        }
    }

    private void sendAdCategoryChanged(AdCategoryChangedEvent event) {
        userRepository.findById(event.ownerId())
                .map(User::getEmail)
                .filter(StringUtils::hasText)
                .ifPresentOrElse(
                        email -> {
                            String subject = "Изменена категория объявления";
                            String text = "Объявление №" + event.adId() + ": категория изменена (было "
                                    + event.oldCategoryId() + ", стало " + event.newCategoryId() + ").";
                            sendSimpleMessage(email, subject, text);
                        },
                        () -> log.warn("AD_CATEGORY_CHANGED: no user/email for ownerId={}", event.ownerId()));
    }

    private void sendSimpleMessage(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("notification email sent: to={} subject={}", to, subject);
        } catch (Exception e) {
            log.error("notification email failed: to={} subject={} - {}", to, subject, e.getMessage(), e);
        }
    }
}


