package com.paylume.hr;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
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
                      OffsetDateTime sentAt, OffsetDateTime acceptedAt) {}

    private final HrService hr;
    private final JdbcClient jdbc;
    private final PasswordResetService passwordResets;

    InvitationController(HrService hr, JdbcClient jdbc, PasswordResetService passwordResets) {
        this.hr = hr; this.jdbc = jdbc; this.passwordResets = passwordResets;
    }

    @GetMapping
    List<Invitation> list(Principal principal) {
        HrService.Person owner = owner(principal);
        return jdbc.sql("""
                SELECT i.id, a.name, i.invited_email AS email, i.role, i.status, i.sent_at, i.accepted_at
                FROM account_invitations i JOIN accounts a ON a.id = i.account_id AND a.company_id = i.company_id
                WHERE i.company_id = :company ORDER BY i.status, i.invited_email, i.id
                """).param("company", owner.companyId()).query(Invitation.class).list();
    }

    @PostMapping("/{invitationId}/resend")
    boolean resend(Principal principal, @PathVariable String invitationId) {
        HrService.Person owner = owner(principal);
        var invitation = jdbc.sql("SELECT account_id, status FROM account_invitations WHERE id = :id AND company_id = :company")
                .param("id", invitationId).param("company", owner.companyId())
                .query((row, index) -> new String[]{row.getString("account_id"), row.getString("status")}).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found."));
        if ("ACCEPTED".equals(invitation[1])) throw new ResponseStatusException(HttpStatus.CONFLICT, "This invitation has already been accepted.");
        return passwordResets.sendAccountSetupLink(invitation[0], owner.id());
    }

    private HrService.Person owner(Principal principal) {
        HrService.Person actor = hr.person(principal.getName());
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage invitations.");
        }
        return actor;
    }
}
