package com.workharbor.hr.security;

import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.PayrollSettingsRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.filter.OncePerRequestFilter;

/** Restricts offboarded employee sessions to the read-only payslip routes during the company retention window. */
class FormerEmployeeAccessFilter extends OncePerRequestFilter {
    private final AccountRepository accounts;
    private final PayrollSettingsRepository payrollSettings;

    FormerEmployeeAccessFilter(AccountRepository accounts, PayrollSettingsRepository payrollSettings) {
        this.accounts = accounts;
        this.payrollSettings = payrollSettings;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof UserDetails user) {
            AccountEntity account = accounts.findByEmailIgnoreCase(user.getUsername()).orElse(null);
            if (account != null && "OFFBOARDED".equals(account.getEmploymentStatus())) {
                int accessDays = account.getCompanyId() == null ? 90 : payrollSettings.findById(account.getCompanyId())
                        .map(value -> value.getFormerEmployeeReadOnlyDays() == null ? 90 : value.getFormerEmployeeReadOnlyDays())
                        .orElse(90);
                LocalDate accessThrough = account.getEndDate() == null ? null : account.getEndDate().plusDays(accessDays);
                if (accessThrough == null || LocalDate.now().isAfter(accessThrough)) {
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
                var formerRole = new SimpleGrantedAuthority("ROLE_FORMER_EMPLOYEE");
                if (!authentication.getAuthorities().contains(formerRole)) {
                    var former = new UsernamePasswordAuthenticationToken(authentication.getPrincipal(),
                            authentication.getCredentials(), List.of(formerRole));
                    former.setDetails(authentication.getDetails());
                    SecurityContextHolder.getContext().setAuthentication(former);
                }
            } else if (account != null && authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_FORMER_EMPLOYEE"))) {
                var restored = new UsernamePasswordAuthenticationToken(authentication.getPrincipal(),
                        authentication.getCredentials(), List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole())));
                restored.setDetails(authentication.getDetails());
                SecurityContextHolder.getContext().setAuthentication(restored);
            }
        }
        chain.doFilter(request, response);
    }
}
