package com.workharbor.hr;

import com.workharbor.hr.entity.AttendanceEditHistoryEntity;
import com.workharbor.hr.entity.AttendanceMonthEntity;
import com.workharbor.hr.entity.AttendanceRecordEntity;
import com.workharbor.hr.entity.HolidayEntity;
import com.workharbor.hr.entity.LeaveRequestEntity;
import com.workharbor.hr.repository.AttendanceEditHistoryRepository;
import com.workharbor.hr.repository.AttendanceMonthRepository;
import com.workharbor.hr.repository.AttendanceRecordRepository;
import com.workharbor.hr.repository.HolidayRepository;
import com.workharbor.hr.repository.PayrollRunRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class LeaveAttendanceService {
    private final AttendanceRecordRepository attendanceRecords;
    private final AttendanceMonthRepository attendanceMonths;
    private final AttendanceEditHistoryRepository attendanceHistory;
    private final HolidayRepository holidays;
    private final PayrollRunRepository payrollRuns;
    private final CompanyWorkScheduleService workSchedules;

    LeaveAttendanceService(AttendanceRecordRepository attendanceRecords,
                           AttendanceMonthRepository attendanceMonths,
                           AttendanceEditHistoryRepository attendanceHistory,
                           HolidayRepository holidays, PayrollRunRepository payrollRuns,
                           CompanyWorkScheduleService workSchedules) {
        this.attendanceRecords = attendanceRecords;
        this.attendanceMonths = attendanceMonths;
        this.attendanceHistory = attendanceHistory;
        this.holidays = holidays;
        this.payrollRuns = payrollRuns;
        this.workSchedules = workSchedules;
    }

    @Transactional
    void applyApprovedLeave(HrService.Person reviewer, LeaveRequestEntity request) {
        LocalDate start = request.getStartOn();
        LocalDate end = request.getEndOn();
        Set<LocalDate> holidayDates = new HashSet<>(holidays
                .findAllByCompanyIdAndHolidayOnBetween(reviewer.companyId(), start, end).stream()
                .map(HolidayEntity::getHolidayOn).toList());
        Set<java.time.DayOfWeek> weeklyOffDays = workSchedules.daysFor(reviewer.companyId());
        List<LocalDate> workingDays = new ArrayList<>();
        List<LocalDate> conflicts = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            if (weeklyOffDays.contains(date.getDayOfWeek()) || holidayDates.contains(date)) continue;
            ensureMonthOpen(reviewer.companyId(), date);
            if (attendanceRecords.findByCompanyIdAndEmployeeIdAndWorkDate(reviewer.companyId(), request.getEmployeeId(), date).isPresent()) {
                conflicts.add(date);
            } else {
                workingDays.add(date);
            }
        }
        if (!conflicts.isEmpty()) {
            String dates = conflicts.stream().map(LocalDate::toString).limit(8).collect(java.util.stream.Collectors.joining(", "));
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Resolve existing attendance on " + dates + " before approving this leave request.");
        }

        boolean paid = request.getLeaveTypePaid() == null
                ? !"UNPAID".equals(request.getLeaveTypeCode()) : request.getLeaveTypePaid();
        String status = paid ? "ON_PAID_LEAVE" : "ON_UNPAID_LEAVE";
        OffsetDateTime now = OffsetDateTime.now();
        List<AttendanceRecordEntity> created = new ArrayList<>();
        for (LocalDate date : workingDays) {
            AttendanceRecordEntity record = new AttendanceRecordEntity();
            record.setId(UUID.randomUUID().toString());
            record.setCompanyId(reviewer.companyId());
            record.setEmployeeId(request.getEmployeeId());
            record.setLeaveRequestId(request.getId());
            record.setWorkDate(date);
            record.setStatus(status);
            record.setNote("Approved leave · " + request.getLeaveTypeName());
            record.setUpdatedBy(reviewer.id());
            record.setUpdatedAt(now);
            record.setSource("LEAVE_APPROVAL");
            record.setConfirmedBy(reviewer.id());
            record.setConfirmedAt(now);
            created.add(record);
            remember(reviewer.companyId(), reviewer.id(), record, null, "CREATE", now);
        }
        attendanceRecords.saveAll(created);
    }

    @Transactional
    void cancelApprovedLeave(HrService.Person actor, LeaveRequestEntity request) {
        List<AttendanceRecordEntity> linkedRows = attendanceRecords
                .findAllByCompanyIdAndLeaveRequestId(actor.companyId(), request.getId());
        for (AttendanceRecordEntity row : linkedRows) {
            ensureMonthOpen(actor.companyId(), row.getWorkDate());
            if (!"LEAVE_APPROVAL".equals(row.getSource())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Attendance on " + row.getWorkDate() + " was edited after leave approval. Resolve it before cancelling this request.");
            }
        }
        OffsetDateTime now = OffsetDateTime.now();
        for (AttendanceRecordEntity row : linkedRows) {
            remember(actor.companyId(), actor.id(), row, "REMOVED", "DELETE", now);
        }
        attendanceRecords.deleteAll(linkedRows);
    }

    private void ensureMonthOpen(String companyId, LocalDate date) {
        YearMonth month = YearMonth.from(date);
        AttendanceMonthEntity state = attendanceMonths.findByCompanyIdAndPeriodYearAndPeriodMonth(
                companyId, month.getYear(), month.getMonthValue()).orElse(null);
        boolean payrollExists = payrollRuns.existsByCompanyIdAndPeriodYearAndPeriodMonth(
                companyId, month.getYear(), month.getMonthValue());
        if ((state != null && "LOCKED".equals(state.getStatus())) || (state == null && payrollExists)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Attendance for " + month + " is locked. The Company Owner must reopen it before changing leave.");
        }
        if (state == null) {
            AttendanceMonthEntity open = new AttendanceMonthEntity();
            open.setId(UUID.randomUUID().toString());
            open.setCompanyId(companyId);
            open.setPeriodYear(month.getYear());
            open.setPeriodMonth(month.getMonthValue());
            open.setStatus("OPEN");
            open.setUpdatedAt(OffsetDateTime.now());
            attendanceMonths.save(open);
        }
    }

    private void remember(String companyId, String actorId, AttendanceRecordEntity oldRecord,
                          String replacementStatus, String operation, OffsetDateTime when) {
        // TODO hardening: review attendance-history retention and integrity in the end-of-development pass.
        AttendanceEditHistoryEntity change = new AttendanceEditHistoryEntity();
        change.setId(UUID.randomUUID().toString());
        change.setCompanyId(companyId);
        change.setAttendanceRecordId(oldRecord.getId());
        change.setEmployeeId(oldRecord.getEmployeeId());
        change.setWorkDate(oldRecord.getWorkDate());
        change.setOldStatus("CREATE".equals(operation) ? null : oldRecord.getStatus());
        change.setNewStatus("CREATE".equals(operation) ? oldRecord.getStatus() : replacementStatus);
        change.setOldCheckIn("CREATE".equals(operation) ? null : oldRecord.getCheckIn());
        change.setNewCheckIn("CREATE".equals(operation) ? oldRecord.getCheckIn() : null);
        change.setOldCheckOut("CREATE".equals(operation) ? null : oldRecord.getCheckOut());
        change.setNewCheckOut("CREATE".equals(operation) ? oldRecord.getCheckOut() : null);
        change.setOldNote("CREATE".equals(operation) ? null : oldRecord.getNote());
        change.setNewNote("CREATE".equals(operation) ? oldRecord.getNote() : null);
        change.setOldSource("CREATE".equals(operation) ? null : oldRecord.getSource());
        change.setNewSource(oldRecord.getSource());
        change.setOldConfirmedBy("CREATE".equals(operation) ? null : oldRecord.getConfirmedBy());
        change.setNewConfirmedBy("CREATE".equals(operation) ? oldRecord.getConfirmedBy() : null);
        change.setOldConfirmedAt("CREATE".equals(operation) ? null : oldRecord.getConfirmedAt());
        change.setNewConfirmedAt("CREATE".equals(operation) ? oldRecord.getConfirmedAt() : null);
        change.setEditedBy(actorId);
        change.setEditedAt(when);
        attendanceHistory.save(change);
    }
}
