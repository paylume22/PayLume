package com.workharbor.hr;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/recruitment")
@Tag(name = "Recruitment", description = "Company Owners manage candidates and move hired candidates into onboarding.")
class RecruitmentController {
    record CandidateInput(@NotBlank @Size(max = 120) String fullName, @NotBlank @Email @Size(max = 254) String email,
                          @NotBlank @Size(max = 120) String position) {}
    record StageInput(@NotNull RecruitmentService.StageAction action) {}
    record InterviewInput(@NotNull OffsetDateTime interviewAt, @NotBlank @Size(max = 300) String location) {}
    record HireInput(@NotNull LocalDate startDate, @Size(max = 120) String department,
                     @Size(max = 36) String departmentId, @Size(max = 36) String managerId,
                     @DecimalMin("0.01") BigDecimal monthlySalary,
                     @Pattern(regexp = "[A-Za-z]{3}") String salaryCurrency) {}

    private final HrService hr;
    private final RecruitmentService recruitment;

    RecruitmentController(HrService hr, RecruitmentService recruitment) {
        this.hr = hr;
        this.recruitment = recruitment;
    }

    @GetMapping
    @Operation(summary = "List candidates in the signed-in company", description = "Returns newest candidates first.")
    List<RecruitmentService.Candidate> list(Principal principal) {
        return recruitment.list(hr.person(principal.getName()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a candidate", description = "New candidates enter the Applied stage.")
    @ApiResponse(responseCode = "201", description = "Candidate added", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid candidate name, email, or position")
    RecruitmentService.Candidate create(Principal principal, @Valid @RequestBody CandidateInput input) {
        return recruitment.add(hr.person(principal.getName()), input.fullName(), input.email(), input.position());
    }

    @PatchMapping("/{id}/stage")
    @Operation(summary = "Shortlist, record an offer, or reject a candidate")
    @ApiResponse(responseCode = "200", description = "Candidate stage updated", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Missing or invalid stage action")
    @ApiResponse(responseCode = "404", description = "Candidate not found in the signed-in company")
    @ApiResponse(responseCode = "409", description = "The current stage does not allow this action")
    RecruitmentService.Candidate changeStage(Principal principal, @PathVariable String id, @Valid @RequestBody StageInput input) {
        return recruitment.changeStage(hr.person(principal.getName()), id, input.action());
    }

    @PutMapping("/{id}/interview")
    @Operation(summary = "Schedule or reschedule an interview",
            description = "Provide a future date and time with a UTC offset, plus a location or meeting link.")
    @ApiResponse(responseCode = "200", description = "Interview saved", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid interview details or interview time is in the past")
    @ApiResponse(responseCode = "404", description = "Candidate not found in the signed-in company")
    @ApiResponse(responseCode = "409", description = "The candidate has not been shortlisted or has moved beyond interviews")
    RecruitmentService.Candidate schedule(Principal principal, @PathVariable String id, @Valid @RequestBody InterviewInput input) {
        return recruitment.scheduleInterview(hr.person(principal.getName()), id, input.interviewAt(), input.location());
    }

    @PostMapping("/{id}/hire")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Hire a candidate and start onboarding",
            description = "Requires a recorded offer, a start date, and a department. An employee setup link is available after offer acceptance is recorded.")
    @ApiResponse(responseCode = "201", description = "Employee created in onboarding", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid onboarding details")
    @ApiResponse(responseCode = "404", description = "Candidate or department not found in the signed-in company")
    @ApiResponse(responseCode = "409", description = "Candidate cannot be hired from the current stage or the email is already registered")
    RecruitmentService.HireResult hire(Principal principal, @PathVariable String id, @Valid @RequestBody HireInput input) {
        return recruitment.hire(hr.person(principal.getName()), id, input.startDate(), input.department(),
                input.departmentId(), input.managerId(), input.monthlySalary(), input.salaryCurrency());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> knownError(ResponseStatusException failure) {
        return ResponseEntity.status(failure.getStatusCode())
                .body(Map.of("message", Objects.requireNonNullElse(failure.getReason(), "Recruitment request failed.")));
    }

    @ExceptionHandler({ MethodArgumentNotValidException.class, HttpMessageNotReadableException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalidInput() {
        return Map.of("message", "Check the required candidate, interview, or onboarding details.");
    }
}
