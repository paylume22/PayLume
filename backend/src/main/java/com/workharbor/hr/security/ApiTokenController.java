package com.workharbor.hr.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/auth", consumes = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "API tokens")
@ConditionalOnProperty(prefix = "app.security.jwt", name = "enabled", havingValue = "true")
class ApiTokenController {
    record Credentials(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {}
    record RefreshInput(@NotBlank @Size(max = 100) String refreshToken) {}

    private final ApiTokenService tokens;

    ApiTokenController(ApiTokenService tokens) {
        this.tokens = tokens;
    }

    @PostMapping("/token")
    @Operation(summary = "Exchange account credentials for a JWT and a refresh token")
    ResponseEntity<ApiTokenService.TokenPair> token(@Valid @RequestBody Credentials input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tokens.login(input.email(), input.password()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate the refresh token and issue a fresh access token")
    ResponseEntity<ApiTokenService.TokenPair> refresh(@Valid @RequestBody RefreshInput input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tokens.refresh(input.refreshToken()));
    }

    @PostMapping("/revoke")
    @Operation(summary = "Revoke the refresh session and its access tokens")
    ResponseEntity<Void> revoke(@Valid @RequestBody RefreshInput input) {
        tokens.revoke(input.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
