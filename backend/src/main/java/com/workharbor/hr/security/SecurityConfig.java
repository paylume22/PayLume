package com.workharbor.hr.security;

import jakarta.servlet.DispatcherType;
import java.util.Locale;
import java.time.LocalDate;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.PayrollSettingsRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);
    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(AccountRepository accounts, PayrollSettingsRepository payrollSettings) {
        return email -> accounts.findByEmailIgnoreCase(email.strip().toLowerCase(Locale.ROOT))
                .map(account -> {
                    boolean offboarded = "OFFBOARDED".equals(account.getEmploymentStatus());
                    int accessDays = account.getCompanyId() == null ? 90 : payrollSettings.findById(account.getCompanyId())
                            .map(value -> value.getFormerEmployeeReadOnlyDays() == null ? 90 : value.getFormerEmployeeReadOnlyDays())
                            .orElse(90);
                    boolean accessOpen = offboarded && account.getEndDate() != null
                            && !LocalDate.now().isAfter(account.getEndDate().plusDays(accessDays));
                    return User.withUsername(account.getEmail())
                            .password(account.getPasswordHash())
                            .disabled(offboarded && !accessOpen)
                            .roles(accessOpen ? "FORMER_EMPLOYEE" : account.getRole()).build();
                })
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, AccountRepository accounts,
                                 PayrollSettingsRepository payrollSettings) throws Exception {
        http.authorizeHttpRequests(SecurityConfig::authorizeRoutes)
                .formLogin(login -> login.loginPage("/")
                        .loginProcessingUrl("/api/login")
                        .usernameParameter("email")
                        .successHandler((request, response, authentication) -> response.setStatus(204))
                        .failureHandler((request, response, error) -> {
                            // Do not log the submitted email/password or expose exception details to the client.
                            log.warn("Sign-in failed ({}).", error.getClass().getSimpleName(), error);
                            response.setStatus(401);
                        }))
                .logout(logout -> logout.logoutUrl("/api/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
                .sessionManagement(session -> session.maximumSessions(-1)
                        .sessionRegistry(sessionRegistry())
                        .expiredSessionStrategy(event -> event.getResponse().sendError(401)))
                .addFilterBefore(new FormerEmployeeAccessFilter(accounts, payrollSettings),
                        org.springframework.security.web.access.intercept.AuthorizationFilter.class)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, error) -> response.setStatus(401))
                        .accessDeniedHandler((request, response, error) -> response.setStatus(403)));
        return http.build();
    }

    static void authorizeRoutes(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry routes) {
        // Matchers grant endpoint access. Services still verify company and record ownership.
        routes
            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
            .requestMatchers(HttpMethod.GET, "/", "/index.html", "/terms.html", "/privacy.html", "/swagger.html", "/workharbor-mark.png", "/assets/**",
                    "/api/health", "/api/csrf", "/v3/api-docs", "/v3/api-docs.yaml").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/register", "/api/login").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/registration/check").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/password/reset").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/company-profile/logo")
                    .hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE", "FORMER_EMPLOYEE")
            .requestMatchers("/api/company-profile", "/api/company-profile/logo", "/api/company-setup/**")
                    .hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/companies").hasRole("OWNER")
            .requestMatchers("/api/recruitment", "/api/recruitment/**").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/people").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.POST, "/api/people/import").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.GET, "/api/people/*/payroll-details").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.POST, "/api/people/*/payroll-details/reveal").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.PUT, "/api/people/*/payroll-details").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/people/*/payroll-details/statutory-settings").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people/*/payroll-details/change-request").hasAnyRole("MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/bank-details/change-requests").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/bank-details/change-requests/*/reveal").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/bank-details/change-requests/*").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/people/*/role").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/people/*").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/people/*/manager").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/people/*/lifecycle").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people/*/rehire").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/organization/**", "/api/leave-policies", "/api/leave-policies/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/security/sessions/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/invitations", "/api/invitations/**").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/attendance").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers("/api/attendance/settings").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/attendance/month", "/api/attendance/history").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/attendance/readiness").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.POST, "/api/attendance/confirm").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.POST, "/api/attendance/batch").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.POST, "/api/attendance/reopen").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/attendance/my").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.PUT, "/api/people/*/attendance").hasAnyRole("COMPANY_ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.GET, "/api/people/*/pay-components").hasAnyRole("COMPANY_ADMIN", "EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/people/*/salary-revisions").hasAnyRole("COMPANY_ADMIN", "EMPLOYEE")
            .requestMatchers(HttpMethod.POST, "/api/people/*/salary-revisions/preview", "/api/people/*/salary-revisions").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people/*/offer-letter/generate").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people/*/offer-acceptance").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/people/*/pay-components").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/pay-components/*/wage-classification").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/pay-components/*").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/payroll/attendance-readiness").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/payroll/settings", "/api/payroll/runs", "/api/payroll/runs/**",
                    "/api/payroll/advances", "/api/payroll/advances/**",
                    "/api/payroll/bonuses", "/api/payroll/bonuses/**",
                    "/api/payroll/minimum-wages", "/api/payroll/minimum-wages/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/payroll/settlements", "/api/payroll/settlements/**",
                    "/api/payroll/leave-encashment", "/api/payroll/leave-encashment/**",
                    "/api/payroll/gratuity/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/payroll/rules", "/api/payroll/rules/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/payroll/rule-presets").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/payroll/my-payslips", "/api/payroll/payslips/*", "/api/payroll/my-settlements",
                    "/api/payroll/payslips/*/pdf", "/api/payroll/settlement-payslips/*/pdf", "/api/payroll/my-payslips/summary")
                    .hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE", "FORMER_EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/payroll/notifications").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.PUT, "/api/payroll/notifications/*/*/read").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.POST, "/api/password").hasAnyRole("OWNER", "COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers("/api/onboarding/my-tasks").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers("/api/onboarding/templates/**").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/people/*/profile", "/api/people/*/tasks", "/api/people/*/tasks/*",
                    "/api/people/*/documents", "/api/people/*/balances", "/api/people/*/balance-adjustments",
                    "/api/people/*/goals", "/api/people/*/reviews", "/api/people/*/development", "/api/people/*/history", "/api/people/*/absences")
                    .hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers("/api/people/*/goals/*", "/api/employee-goals/*")
                    .hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers("/api/employee-profile", "/api/employee-documents", "/api/employee-balances",
                    "/api/employee-goals", "/api/employee-reviews", "/api/employee-development", "/api/employment-history", "/api/employee-absences",
                    "/api/documents/*")
                    .hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/audit").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/holidays").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/holidays/*").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/holidays/*").hasRole("COMPANY_ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/holidays").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.GET, "/api/leave-types").hasAnyRole("COMPANY_ADMIN", "MANAGER", "EMPLOYEE")
            .requestMatchers(HttpMethod.POST, "/api/leave-types").hasRole("COMPANY_ADMIN")
            .requestMatchers("/api/leave", "/api/leave/**").hasAnyRole("MANAGER", "EMPLOYEE")
            .requestMatchers("/api/reviews", "/api/reviews/*").hasAnyRole("MANAGER", "COMPANY_ADMIN")
            .requestMatchers("/api/me", "/api/password", "/api/logout").authenticated()
            .anyRequest().denyAll();
    }
}
