package com.paylume.hr;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/mfa")
class MfaController {
    private static final Logger log = LoggerFactory.getLogger(MfaController.class);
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

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> handleMfaRejection(ResponseStatusException failure) {
        HttpStatusCode status = failure.getStatusCode();
        if (status.is5xxServerError()) {
            log.error("MFA request failed with HTTP {}.", status.value(), failure);
        } else {
            log.warn("MFA request was rejected with HTTP {}.", status.value(), failure);
        }
        return ResponseEntity.status(status).body(Map.of("message", "MFA could not be completed. Check your code and try again."));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Map<String, String>> handleInvalidMfaInput(Exception failure) {
        log.info("MFA request had invalid input ({}).", failure.getClass().getSimpleName());
        return ResponseEntity.badRequest().body(Map.of("message", "Enter a valid authentication code."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, String>> handleUnexpectedMfaFailure(Exception failure) {
        log.error("Unexpected MFA endpoint failure.", failure);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Could not complete the request. Try again."));
    }
}
