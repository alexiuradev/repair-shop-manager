package com.repairshop.notification.config;

import com.repairshop.notification.service.NotificationDelivery;
import com.repairshop.notification.service.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class NotificationDeliveryConfiguration {

    @Bean
    @ConditionalOnProperty(name = "app.notifications.delivery", havingValue = "log", matchIfMissing = true)
    NotificationSender logNotificationSender() {
        return new LogNotificationSender();
    }

    @Bean
    @ConditionalOnProperty(name = "app.notifications.delivery", havingValue = "smtp")
    NotificationSender smtpNotificationSender(
            JavaMailSender javaMailSender,
            @Value("${spring.mail.host:}") String host,
            @Value("${app.notifications.from:}") String from) {
        if (host.isBlank() || from.isBlank()) {
            throw new IllegalStateException(
                    "Configure SMTP_HOST and NOTIFICATION_FROM when SMTP delivery is enabled.");
        }
        return new SmtpNotificationSender(javaMailSender, from);
    }

    private static class LogNotificationSender implements NotificationSender {

        private static final Logger logger = LoggerFactory.getLogger(LogNotificationSender.class);

        @Override
        public void send(NotificationDelivery delivery) {
            logger.info("Local customer notification\nTo: {}\nSubject: {}\n\n{}",
                    delivery.recipient(), delivery.subject(), delivery.body());
        }
    }

    private static class SmtpNotificationSender implements NotificationSender {

        private final JavaMailSender mailSender;
        private final String from;

        private SmtpNotificationSender(JavaMailSender mailSender, String from) {
            this.mailSender = mailSender;
            this.from = from;
        }

        @Override
        public void send(NotificationDelivery delivery) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(delivery.recipient());
            message.setSubject(delivery.subject());
            message.setText(delivery.body());
            mailSender.send(message);
        }
    }
}
