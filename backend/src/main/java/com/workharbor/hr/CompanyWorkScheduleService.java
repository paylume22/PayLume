package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.CompanyWorkScheduleEntity;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.CompanyWorkScheduleRepository;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class CompanyWorkScheduleService {
    record Settings(List<String> weeklyOffDays) {}

    private final CompanyWorkScheduleRepository schedules;
    private final CompanyAuditEventRepository auditEvents;

    CompanyWorkScheduleService(CompanyWorkScheduleRepository schedules, CompanyAuditEventRepository auditEvents) {
        this.schedules = schedules;
        this.auditEvents = auditEvents;
    }

    Settings settings(HrService.Person actor) {
        requireOwner(actor);
        return new Settings(names(daysFor(actor.companyId())));
    }

    @Transactional
    Settings update(HrService.Person actor, List<String> requestedDays) {
        requireOwner(actor);
        if (requestedDays == null) throw badRequest("Choose the company’s weekly off days.");
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String value : requestedDays) {
            if (value == null) throw badRequest("Choose valid weekdays for the weekly off schedule.");
            DayOfWeek day;
            try { day = DayOfWeek.valueOf(value.strip().toUpperCase(java.util.Locale.ROOT)); }
            catch (IllegalArgumentException ex) { throw badRequest("Choose valid weekdays for the weekly off schedule."); }
            if (!days.add(day)) throw badRequest("Choose each weekly off day once.");
        }

        List<String> before = names(daysFor(actor.companyId()));
        List<String> after = names(days);
        CompanyWorkScheduleEntity stored = schedules.findById(actor.companyId()).orElseGet(() -> {
            CompanyWorkScheduleEntity created = new CompanyWorkScheduleEntity();
            created.setCompanyId(actor.companyId());
            return created;
        });
        stored.setWeeklyOffDays(String.join(",", after));
        schedules.save(stored);
        if (!before.equals(after)) {
            CompanyAuditEventEntity event = new CompanyAuditEventEntity();
            event.setId(UUID.randomUUID().toString());
            event.setCompanyId(actor.companyId());
            event.setActorId(actor.id());
            event.setAction(HrService.AuditAction.WEEKLY_OFF_DAYS_UPDATED.name());
            event.setTargetId(actor.companyId());
            event.setTargetLabel("Weekly off days");
            event.setDetails(String.join(", ", before) + " → " + String.join(", ", after));
            event.setCreatedAt(OffsetDateTime.now());
            auditEvents.save(event);
        }
        return new Settings(after);
    }

    Set<DayOfWeek> daysFor(String companyId) {
        CompanyWorkScheduleEntity stored = schedules.findById(companyId).orElse(null);
        if (stored == null) return EnumSet.of(DayOfWeek.SUNDAY);
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (stored.getWeeklyOffDays() == null || stored.getWeeklyOffDays().isBlank()) return days;
        for (String value : stored.getWeeklyOffDays().split(",")) {
            try { days.add(DayOfWeek.valueOf(value.strip())); }
            catch (IllegalArgumentException ignored) { /* Ignore legacy invalid values; Owner can replace the setting. */ }
        }
        return days;
    }

    private static List<String> names(Set<DayOfWeek> days) {
        List<String> result = new ArrayList<>(days.stream().map(DayOfWeek::name).toList());
        result.sort(Comparator.comparing(day -> DayOfWeek.valueOf(day).getValue()));
        return List.copyOf(result);
    }

    private static void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
