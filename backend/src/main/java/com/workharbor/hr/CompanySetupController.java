package com.workharbor.hr;

import static org.springframework.http.HttpStatus.NO_CONTENT;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.security.Principal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.Base64;

@RestController
@RequestMapping("/api")
class CompanySetupController {
    record CompanyProfileInput(@NotBlank @Size(max = 120) String companyName,
                               @NotBlank @Size(max = 100) String country,
                               @NotBlank @Size(max = 80) String timezone,
                               @Size(max = 120) String industry,
                               @Size(max = 20) String companySize,
                               @Size(max = 500) String businessAddress,
                               @Size(max = 254) String website) {}
    record SetupProgress(@Min(0) @Max(4) int step) {}

    private final HrService hr;
    private final CompanySetupService setup;

    CompanySetupController(HrService hr, CompanySetupService setup) {
        this.hr = hr;
        this.setup = setup;
    }

    @GetMapping("/company-profile")
    CompanySetupService.Profile profile(Principal principal) {
        return setup.profile(hr.person(principal.getName()));
    }

    @PutMapping("/company-profile")
    CompanySetupService.Profile updateProfile(Principal principal, @Valid @RequestBody CompanyProfileInput input) {
        return setup.updateProfile(hr.person(principal.getName()), new CompanySetupService.ProfileUpdate(
                input.companyName(), input.country(), input.timezone(), input.industry(), input.companySize(),
                input.businessAddress(), input.website()));
    }

    @PutMapping(value = "/company-profile/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @org.springframework.web.bind.annotation.ResponseStatus(NO_CONTENT)
    void uploadLogo(Principal principal, @RequestPart("file") MultipartFile file) {
        setup.updateLogo(hr.person(principal.getName()), file);
    }

    @GetMapping("/company-profile/logo")
    ResponseEntity<byte[]> logo(Principal principal) {
        CompanySetupService.Logo logo = setup.logo(hr.person(principal.getName()));
        byte[] bytes = Base64.getDecoder().decode(logo.data());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(logo.contentType()));
        headers.setContentDisposition(ContentDisposition.inline().filename("company-logo").build());
        headers.setContentLength(bytes.length);
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("private, no-store");
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @DeleteMapping("/company-profile/logo")
    @org.springframework.web.bind.annotation.ResponseStatus(NO_CONTENT)
    void deleteLogo(Principal principal) { setup.deleteLogo(hr.person(principal.getName())); }

    @PostMapping("/company-setup/complete")
    @org.springframework.web.bind.annotation.ResponseStatus(NO_CONTENT)
    void complete(Principal principal) { setup.complete(hr.person(principal.getName())); }

    @PatchMapping("/company-setup/progress")
    @org.springframework.web.bind.annotation.ResponseStatus(NO_CONTENT)
    void saveProgress(Principal principal, @Valid @RequestBody SetupProgress input) {
        setup.saveProgress(hr.person(principal.getName()), input.step());
    }
}
