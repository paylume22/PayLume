package com.workharbor.hr;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.List;
import com.workharbor.hr.entity.AccountInvitationEntity;
import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.repository.AccountInvitationRepository;
import com.workharbor.hr.repository.AccountRepository;
import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/invitations")
class InvitationController {
    record Invitation(String id, String name, String email, String role, String status,
                      OffsetDateTime linkGeneratedAt, OffsetDateTime acceptedAt, boolean offerAccepted) {}
    record SetupLink(String setupUrl) {}
    private final HrService hr;
    private final AccountInvitationRepository invitations;
    private final AccountRepository accounts;
    private final AccountSetupService accountSetup;
    private final EmployeeService employees;

    InvitationController(HrService hr, AccountInvitationRepository invitations, AccountRepository accounts,
                         AccountSetupService accountSetup, EmployeeService employees) {
        this.hr = hr; this.invitations = invitations; this.accounts = accounts; this.accountSetup = accountSetup;
        this.employees = employees;
    }

    @GetMapping
    List<Invitation> list(Principal principal) {
        HrService.Person owner = owner(principal);
        return invitations.findAllByCompanyIdOrderByStatusAscInvitedEmailAscIdAsc(owner.companyId()).stream()
                .map(invitation -> toInvitation(invitation, owner)).toList();
    }

    @PostMapping("/{invitationId}/resend")
    SetupLink regenerate(Principal principal, @PathVariable String invitationId) {
        HrService.Person owner = owner(principal);
        var invitation = invitations.findByIdAndCompanyId(invitationId, owner.companyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found."));
        if ("ACCEPTED".equals(invitation.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "This invitation has already been accepted.");
        if ("EMPLOYEE".equals(invitation.getRole()) && !employees.offerAccepted(owner, invitation.getAccountId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record the employee’s offer acceptance before generating an account setup link.");
        }
        return new SetupLink(accountSetup.createAccountSetupLink(invitation.getAccountId(), owner.id()));
    }

    private Invitation toInvitation(AccountInvitationEntity invitation, HrService.Person owner) {
        AccountEntity account = accounts.findByIdAndCompanyId(invitation.getAccountId(), owner.companyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation account not found."));
        return new Invitation(invitation.getId(), account.getName(), invitation.getInvitedEmail(), invitation.getRole(),
                invitation.getStatus(), invitation.getSentAt(), invitation.getAcceptedAt(),
                !"EMPLOYEE".equals(invitation.getRole()) || employees.offerAccepted(owner, invitation.getAccountId()));
    }

    private HrService.Person owner(Principal principal) {
        HrService.Person actor = hr.person(principal.getName());
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage invitations.");
        }
        return actor;
    }
}
