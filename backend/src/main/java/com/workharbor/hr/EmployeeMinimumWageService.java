package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.EmployeeMinimumWageEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.EmployeeMinimumWageRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class EmployeeMinimumWageService {
    record SettingInput(BigDecimal minimumMonthlyWage) {}
    record SettingView(String employeeId, String employeeName, BigDecimal minimumMonthlyWage, OffsetDateTime updatedAt) {}

    private final EmployeeMinimumWageRepository settings;
    private final AccountRepository accounts;
    private final CompanyAuditEventRepository auditEvents;

    EmployeeMinimumWageService(EmployeeMinimumWageRepository settings, AccountRepository accounts,
                               CompanyAuditEventRepository auditEvents) {
        this.settings = settings; this.accounts = accounts; this.auditEvents = auditEvents;
    }

    @Transactional(readOnly = true)
    List<SettingView> list(HrService.Person actor) {
        requireOwner(actor);
        return settings.findAllByCompanyIdOrderByEmployeeIdAsc(actor.companyId()).stream().map(this::view).toList();
    }

    @Transactional
    SettingView update(HrService.Person actor, String employeeId, SettingInput input) {
        requireOwner(actor);
        if (input == null || input.minimumMonthlyWage() == null || input.minimumMonthlyWage().signum() <= 0
                || input.minimumMonthlyWage().scale() > 2)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a positive minimum monthly wage with up to two decimals.");
        var employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found in this company."));
        EmployeeMinimumWageEntity setting = settings.findByCompanyIdAndEmployeeId(actor.companyId(), employeeId)
                .orElseGet(EmployeeMinimumWageEntity::new);
        BigDecimal old = setting.getMinimumMonthlyWage();
        setting.setEmployeeId(employeeId); setting.setCompanyId(actor.companyId());
        setting.setMinimumMonthlyWage(input.minimumMonthlyWage().setScale(2, RoundingMode.HALF_UP));
        setting.setUpdatedBy(actor.id()); setting.setUpdatedAt(OffsetDateTime.now()); settings.save(setting);
        // TODO hardening: include minimum-wage setting events in the final audit retention and integrity review.
        CompanyAuditEventEntity event = new CompanyAuditEventEntity(); event.setId(UUID.randomUUID().toString());
        event.setCompanyId(actor.companyId()); event.setActorId(actor.id()); event.setAction("MIN_WAGE_SETTING_UPDATED");
        event.setTargetId(employeeId); event.setTargetLabel(employee.getName().length() > 120 ? employee.getName().substring(0, 120) : employee.getName());
        event.setDetails("Minimum monthly wage changed from " + old + " to " + setting.getMinimumMonthlyWage() + ".");
        event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
        return view(setting);
    }

    BigDecimal configuredMinimum(String companyId, String employeeId) {
        return settings.findByCompanyIdAndEmployeeId(companyId, employeeId)
                .map(EmployeeMinimumWageEntity::getMinimumMonthlyWage).orElse(null);
    }

    private SettingView view(EmployeeMinimumWageEntity setting) {
        String name = accounts.findByIdAndCompanyId(setting.getEmployeeId(), setting.getCompanyId())
                .map(person -> person.getName()).orElse("Former employee");
        return new SettingView(setting.getEmployeeId(), name, setting.getMinimumMonthlyWage(), setting.getUpdatedAt());
    }
    private static void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage minimum-wage settings.");
    }
}
