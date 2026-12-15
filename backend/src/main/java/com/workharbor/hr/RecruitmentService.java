package com.workharbor.hr;

import com.workharbor.hr.entity.RecruitmentCandidateEntity;
import com.workharbor.hr.repository.DepartmentRepository;
import com.workharbor.hr.repository.RecruitmentCandidateRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class RecruitmentService {
    enum Stage { APPLIED, SHORTLISTED, INTERVIEW_SCHEDULED, OFFERED, HIRED, REJECTED }
    enum StageAction { SHORTLIST, RECORD_OFFER, REJECT }

    record Candidate(String id, String fullName, String email, String position, Stage stage,
                     OffsetDateTime interviewAt, String interviewLocation, String employeeId, OffsetDateTime createdAt) {}
    record HireResult(String employeeId, String email, String setupUrl, String offerLetterDocumentId) {}

    private final RecruitmentCandidateRepository candidates;
    private final DepartmentRepository departments;
    private final TeamMemberProvisioningService provisioning;
    private final HrService hr;

    RecruitmentService(RecruitmentCandidateRepository candidates, DepartmentRepository departments,
                       TeamMemberProvisioningService provisioning, HrService hr) {
        this.candidates = candidates;
        this.departments = departments;
        this.provisioning = provisioning;
        this.hr = hr;
    }

    @Transactional(readOnly = true)
    public List<Candidate> list(HrService.Person actor) {
        requireCompanyOwner(actor);
        return candidates.findAllByCompanyIdOrderByCreatedAtDescIdDesc(actor.companyId()).stream()
                .map(RecruitmentService::candidate).toList();
    }

    @Transactional
    public Candidate add(HrService.Person actor, String name, String email, String position) {
        requireCompanyOwner(actor);
        var record = new RecruitmentCandidateEntity();
        record.setCompanyId(actor.companyId());
        record.setFullName(name.strip());
        record.setEmail(email.strip().toLowerCase(Locale.ROOT));
        record.setPosition(position.strip());
        record.setStage(Stage.APPLIED.name());
        record.setCreatedAt(OffsetDateTime.now());
        record = candidates.save(record);
        audit(actor, record, HrService.AuditAction.CANDIDATE_ADDED);
        return candidate(record);
    }

    @Transactional
    public Candidate changeStage(HrService.Person actor, String id, StageAction action) {
        var record = lockCandidate(actor, id);
        Stage current = Stage.valueOf(record.getStage());
        Stage next = switch (action) {
            case SHORTLIST -> current == Stage.APPLIED ? Stage.SHORTLISTED : null;
            case RECORD_OFFER -> current == Stage.INTERVIEW_SCHEDULED ? Stage.OFFERED : null;
            case REJECT -> current != Stage.HIRED && current != Stage.REJECTED ? Stage.REJECTED : null;
        };
        if (next == null) {
            throw invalidTransition("The candidate's current stage does not allow this action.");
        }
        record.setStage(next.name());
        audit(actor, record, HrService.AuditAction.CANDIDATE_STAGE_CHANGED);
        return candidate(record);
    }

    @Transactional
    public Candidate scheduleInterview(HrService.Person actor, String id, OffsetDateTime at, String location) {
        var record = lockCandidate(actor, id);
        Stage current = Stage.valueOf(record.getStage());
        if (current != Stage.SHORTLISTED && current != Stage.INTERVIEW_SCHEDULED) {
            throw invalidTransition("Shortlist the candidate before scheduling an interview.");
        }
        if (!at.isAfter(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a future interview time.");
        }
        record.setStage(Stage.INTERVIEW_SCHEDULED.name());
        record.setInterviewAt(at);
        record.setInterviewLocation(location.strip());
        audit(actor, record, HrService.AuditAction.CANDIDATE_INTERVIEW_SCHEDULED);
        return candidate(record);
    }

    @Transactional
    public HireResult hire(HrService.Person actor, String id, LocalDate startDate, String departmentName,
                           String departmentId, String managerId, BigDecimal monthlySalary, String salaryCurrency) {
        var record = lockCandidate(actor, id);
        if (!Stage.OFFERED.name().equals(record.getStage())) {
            throw invalidTransition("Record an offer before starting onboarding.");
        }
        String selectedDepartmentId = departmentId == null || departmentId.isBlank() ? null : departmentId;
        String department = selectedDepartmentId == null ? departmentName
                : departments.findByIdAndCompanyId(selectedDepartmentId, actor.companyId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found.")).getName();
        if (department == null || department.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter or select a department.");
        }
        // Keep the employee, setup link, and candidate update in one transaction so onboarding cannot start twice.
        var employee = provisioning.addPerson(actor, record.getFullName(), record.getEmail(), HrService.Role.EMPLOYEE,
                managerId, startDate, record.getPosition(), department, selectedDepartmentId, null, null,
                monthlySalary, salaryCurrency);
        record.setStage(Stage.HIRED.name());
        record.setEmployeeId(employee.id());
        audit(actor, record, HrService.AuditAction.CANDIDATE_HIRED);
        return new HireResult(employee.id(), employee.email(), employee.setupUrl(), employee.offerLetterDocumentId());
    }

    private RecruitmentCandidateEntity lockCandidate(HrService.Person actor, String id) {
        requireCompanyOwner(actor);
        return candidates.findByIdAndCompanyId(id, actor.companyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidate not found."));
    }

    private static void requireCompanyOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage recruitment.");
        }
    }

    private void audit(HrService.Person actor, RecruitmentCandidateEntity record, HrService.AuditAction action) {
        // Keep candidate contact details out of the general company audit feed.
        hr.audit(actor.companyId(), actor.id(), action, record.getId(), record.getPosition());
    }

    private static Candidate candidate(RecruitmentCandidateEntity record) {
        return new Candidate(record.getId(), record.getFullName(), record.getEmail(), record.getPosition(),
                Stage.valueOf(record.getStage()), record.getInterviewAt(), record.getInterviewLocation(),
                record.getEmployeeId(), record.getCreatedAt());
    }

    private static ResponseStatusException invalidTransition(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
