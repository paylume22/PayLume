package com.paylume.hr;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mfa")
class MfaController {
    record Code(@NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,12}") String code) {}
    private final MfaService mfa;

    MfaController(MfaService mfa) { this.mfa = mfa; }

    @GetMapping("/status")
    MfaService.Status status(Principal principal, HttpServletRequest request) {
        return mfa.status(principal.getName(), request.getSession(true));
    }

    @PostMapping("/enroll")
    MfaService.Enrollment begin(Principal principal) { return mfa.begin(principal.getName()); }

    @PostMapping("/confirm")
    java.util.List<String> confirm(Principal principal, @Valid @RequestBody Code input, HttpServletRequest request) {
        return mfa.confirm(principal.getName(), input.code(), request.getSession(true));
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verify(Principal principal, @Valid @RequestBody Code input, HttpServletRequest request) {
        mfa.verify(principal.getName(), input.code(), request.getSession(true));
    }
}
