package com.paylume.hr;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

class MfaEnforcementFilter extends OncePerRequestFilter {
    private static final String SESSION_USER = "paylume.mfa.user";
    private final ObjectMapper json;

    MfaEnforcementFilter(ObjectMapper json) { this.json = json; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || path.startsWith("/api/mfa/") || path.equals("/api/csrf")
                || path.equals("/api/logout")) {
            chain.doFilter(request, response); return;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            chain.doFilter(request, response); return;
        }
        boolean required = auth.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_COMPANY_ADMIN")
                || role.getAuthority().equals("ROLE_MANAGER") || role.getAuthority().equals("ROLE_OWNER"));
        if (!required || auth.getName().equals(request.getSession(false) == null ? null
                : request.getSession(false).getAttribute(SESSION_USER))) {
            chain.doFilter(request, response); return;
        }
        response.setStatus(428);
        response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), Map.of("message", "Complete multi-factor authentication to continue."));
    }
}
