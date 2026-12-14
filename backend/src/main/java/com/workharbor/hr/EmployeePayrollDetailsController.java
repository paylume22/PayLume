package com.workharbor.hr;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class EmployeePayrollDetailsController {
    record DetailsRequest(@Size(max = 120) String accountHolderName, @Size(max = 120) String bankName,
                          @Size(max = 100) String accountNumber, @Size(max = 11) String ifsc,
                          @Size(max = 10) String pan, @Size(max = 32) String uan,
                          @Size(max = 32) String esiIpNumber) {
        EmployeePayrollDetailsService.DetailsInput toInput() {
            return new EmployeePayrollDetailsService.DetailsInput(accountHolderName, bankName, accountNumber, ifsc, pan, uan, esiIpNumber);
        }
    }
    record ReviewRequest(@NotNull Boolean approved, @Size(max = 500) String note) {}
    record StatutorySettingsRequest(@NotNull Boolean pfOnActualWages, @NotNull Boolean esiExcluded,
                                   @NotNull Boolean esiDisabledPerson,
                                   @Size(max = 500) String esiExclusionReason) {}

    private final HrService hr;
    private final EmployeePayrollDetailsService payrollDetails;

    EmployeePayrollDetailsController(HrService hr, EmployeePayrollDetailsService payrollDetails) {
        this.hr = hr;
        this.payrollDetails = payrollDetails;
    }

    private HrService.Person me(Principal principal) { return hr.person(principal.getName()); }

    @GetMapping("/people/{employeeId}/payroll-details")
    EmployeePayrollDetailsService.DetailsView getDetails(Principal principal, @PathVariable String employeeId) {
        return payrollDetails.view(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/payroll-details/reveal")
    EmployeePayrollDetailsService.RevealedDetails reveal(Principal principal, @PathVariable String employeeId) {
        return payrollDetails.reveal(me(principal), employeeId);
    }

    @PutMapping("/people/{employeeId}/payroll-details")
    EmployeePayrollDetailsService.DetailsView update(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody DetailsRequest input) {
        return payrollDetails.updateDirectly(me(principal), employeeId, input.toInput());
    }

    @PatchMapping("/people/{employeeId}/payroll-details/statutory-settings")
    EmployeePayrollDetailsService.DetailsView updateStatutorySettings(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody StatutorySettingsRequest input) {
        return payrollDetails.updateStatutorySettings(me(principal), employeeId,
                new EmployeePayrollDetailsService.StatutorySettingsInput(input.pfOnActualWages(), input.esiExcluded(),
                        input.esiDisabledPerson(), input.esiExclusionReason()));
    }

    @PostMapping("/people/{employeeId}/payroll-details/change-request")
    @ResponseStatus(HttpStatus.CREATED)
    EmployeePayrollDetailsService.ChangeRequestView requestChange(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody DetailsRequest input) {
        return payrollDetails.requestChange(me(principal), employeeId, input.toInput());
    }

    @GetMapping("/bank-details/change-requests")
    List<EmployeePayrollDetailsService.ChangeRequestView> pendingRequests(Principal principal) {
        return payrollDetails.pendingRequests(me(principal));
    }

    @PostMapping("/bank-details/change-requests/{requestId}/reveal")
    EmployeePayrollDetailsService.RevealedDetails revealRequest(Principal principal, @PathVariable String requestId) {
        return payrollDetails.revealRequest(me(principal), requestId);
    }

    @PatchMapping("/bank-details/change-requests/{requestId}")
    EmployeePayrollDetailsService.ChangeRequestView review(Principal principal, @PathVariable String requestId,
            @Valid @RequestBody ReviewRequest input) {
        return payrollDetails.review(me(principal), requestId,
                new EmployeePayrollDetailsService.ReviewInput(input.approved(), input.note()));
    }
}
