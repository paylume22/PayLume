package com.workharbor.hr;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding/templates")
class OnboardingTemplateController {
    record TemplateInput(@NotBlank @Size(max = 120) String name, @NotBlank String targetRole,
                         @Size(max = 36) String departmentId) {}
    record ItemInput(@NotBlank String itemType, @NotBlank @Size(max = 160) String title,
                     @Size(max = 500) String description, @Min(0) @Max(365) int dueAfterDays,
                     @NotBlank String assigneeRole) {}

    private final HrService hr;
    private final EmployeeService employees;

    OnboardingTemplateController(HrService hr, EmployeeService employees) {
        this.hr = hr;
        this.employees = employees;
    }

    @GetMapping
    List<EmployeeService.OnboardingTemplate> list(Principal principal) {
        return employees.onboardingTemplates(hr.person(principal.getName()));
    }

    @PostMapping
    @ResponseStatus(CREATED)
    EmployeeService.OnboardingTemplate create(Principal principal, @Valid @RequestBody TemplateInput input) {
        return employees.createOnboardingTemplate(hr.person(principal.getName()), input.name(), input.targetRole(), input.departmentId());
    }

    @PostMapping("/{templateId}/items")
    @ResponseStatus(CREATED)
    EmployeeService.OnboardingTemplateItem addItem(Principal principal, @PathVariable String templateId,
                                                    @Valid @RequestBody ItemInput input) {
        return employees.addOnboardingTemplateItem(hr.person(principal.getName()), templateId, input.itemType(),
                input.title(), input.description(), input.dueAfterDays(), input.assigneeRole());
    }

    @DeleteMapping("/{templateId}")
    @ResponseStatus(NO_CONTENT)
    void remove(Principal principal, @PathVariable String templateId) {
        employees.deleteOnboardingTemplate(hr.person(principal.getName()), templateId);
    }
}
