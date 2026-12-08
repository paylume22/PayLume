package com.paylume.hr;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
class OnboardingReminderService {
    private static final Logger log = LoggerFactory.getLogger(OnboardingReminderService.class);
    record Reminder(String id, String title, LocalDate dueDate, LocalDate lastRemindedOn,
                    String email, String name, String companyName, String timezone) {}

    private final JdbcClient jdbc;
    private final JavaMailSender mail;
    private final String sender;

    OnboardingReminderService(JdbcClient jdbc, JavaMailSender mail, @Value("${app.mail.from}") String sender) {
        this.jdbc = jdbc;
        this.mail = mail;
        this.sender = sender;
    }

    @Scheduled(cron = "0 0 * * * *")
    void sendDueReminders() {
        List<Reminder> reminders = jdbc.sql("""
                SELECT t.id, t.title, t.due_date, t.last_reminded_on, a.email, a.name,
                       c.name AS company_name, COALESCE(c.timezone, 'UTC') AS timezone
                FROM onboarding_tasks t
                JOIN accounts a ON a.id = t.assigned_to AND a.company_id = t.company_id
                JOIN companies c ON c.id = t.company_id
                WHERE t.completed_at IS NULL AND t.due_date IS NOT NULL AND a.employment_status <> 'OFFBOARDED'
                ORDER BY a.email, t.due_date, t.id
                """).query(Reminder.class).list();
        for (Reminder reminder : reminders) {
            ZoneId zone;
            try { zone = ZoneId.of(reminder.timezone()); } catch (RuntimeException invalidTimezone) { zone = ZoneId.of("UTC"); }
            LocalDate today = LocalDate.now(zone);
            if (reminder.dueDate().isAfter(today) || (reminder.lastRemindedOn() != null && !reminder.lastRemindedOn().isBefore(today))) continue;
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(sender);
                message.setTo(reminder.email());
                message.setSubject("PayLume onboarding reminder: " + reminder.title());
                message.setText("Hello " + reminder.name() + ",\n\nThis onboarding item for " + reminder.companyName()
                        + " is due " + reminder.dueDate() + ":\n\n" + reminder.title()
                        + "\n\nSign in to PayLume to review and complete it.\n");
                mail.send(message);
                jdbc.sql("UPDATE onboarding_tasks SET last_reminded_on = :today WHERE id = :id AND completed_at IS NULL")
                        .param("today", today).param("id", reminder.id()).update();
            } catch (RuntimeException failure) {
                jdbc.sql("UPDATE onboarding_tasks SET last_reminded_on = :today WHERE id = :id AND completed_at IS NULL")
                        .param("today", today).param("id", reminder.id()).update();
                log.warn("Could not send an onboarding reminder to {}. Check SMTP settings.", reminder.email());
            }
        }
    }
}
