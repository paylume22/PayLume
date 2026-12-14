package com.workharbor.hr;

import java.security.Principal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payroll/runs/{runId}")
class BankTransferController {
    private final HrService hr;
    private final BankTransferService transfers;

    BankTransferController(HrService hr, BankTransferService transfers) {
        this.hr = hr;
        this.transfers = transfers;
    }

    @GetMapping("/bank-transfer/readiness")
    BankTransferService.Readiness readiness(Principal principal, @PathVariable String runId) {
        return transfers.readiness(hr.person(principal.getName()), runId);
    }

    @GetMapping("/bank-transfer.csv")
    ResponseEntity<byte[]> download(Principal principal, @PathVariable String runId) {
        BankTransferService.ExportFile file = transfers.export(hr.person(principal.getName()), runId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(file.content());
    }
}
