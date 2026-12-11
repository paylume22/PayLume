package com.paylume.hr;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.CompanyEntity;
import com.paylume.hr.entity.OnboardingTaskEntity;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.CompanyRepository;
import com.paylume.hr.repository.OnboardingTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
class OnboardingReminderService {
    private static final Logger log = LoggerFactory.getLogger(OnboardingReminderService.class);
    record Reminder(String id, String title, LocalDate dueDate, LocalDate lastRemindedOn,
                    String email, String name, String companyName, String timezone) {}

    private final OnboardingTaskRepository tasks;
    private final AccountRepository accounts;
    private final CompanyRepository companies;
    private final JavaMailSender mail;
    private final String sender;

    OnboardingReminderService(OnboardingTaskRepository tasks, AccountRepository accounts, CompanyRepository companies,
            JavaMailSender mail, @Value("${app.mail.from}") String sender) {
        this.tasks = tasks;
        this.accounts = accounts;
        this.companies = companies;
        this.mail = mail;
        this.sender = sender;
    }

    @Scheduled(cron = "0 0 * * * *")
    void sendDueReminders() {
        List<Reminder> reminders = tasks.findAllByCompletedAtIsNullAndDueDateIsNotNullAndAssignedToIsNotNullOrderByDueDateAscIdAsc().stream()
                .map(task -> reminder(task).orElse(null)).filter(java.util.Objects::nonNull)
                .sorted(java.util.Comparator.comparing(Reminder::email).thenComparing(Reminder::dueDate).thenComparing(Reminder::id))
                .toList();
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
                updateReminderDate(reminder, today);
            } catch (RuntimeException failure) {
                updateReminderDate(reminder, today);
                log.warn("Could not send an onboarding reminder to {}. Check SMTP settings.", reminder.email());
            }
        }
    }

    private java.util.Optional<Reminder> reminder(OnboardingTaskEntity task) {
        AccountEntity assignee = accounts.findByIdAndCompanyId(task.getAssignedTo(), task.getCompanyId()).orElse(null);
        if (assignee == null || "OFFBOARDED".equals(assignee.getEmploymentStatus())) return java.util.Optional.empty();
        CompanyEntity company = companies.findById(task.getCompanyId()).orElse(null);
        if (company == null) return java.util.Optional.empty();
        return java.util.Optional.of(new Reminder(task.getId(), task.getTitle(), task.getDueDate(), task.getLastRemindedOn(),
                assignee.getEmail(), assignee.getName(), company.getName(),
                company.getTimezone() == null ? "UTC" : company.getTimezone()));
    }

    private void updateReminderDate(Reminder reminder, LocalDate today) {
        tasks.findById(reminder.id()).filter(task -> task.getCompletedAt() == null).ifPresent(task -> {
            task.setLastRemindedOn(today);
            tasks.save(task);
        });
    }
}
