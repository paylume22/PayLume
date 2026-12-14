package com.workharbor.hr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PayrollCsvTest {
    @Test
    void quotesDisplayNamesAndMarksSpreadsheetSensitivePrefixes() {
        assertEquals("\"Morgan, Taylor \"\"TJ\"\"\"", PayrollCsv.text("Morgan, Taylor \"TJ\""));
        assertEquals("\"Text:  ＠Morgan\"", PayrollCsv.text(" ＠Morgan"));
    }

    @Test
    void preservesLeadingZerosAndRejectsUnsafeIdentifiers() {
        assertEquals("\"00012345\"", PayrollCsv.identifier("00012345", "account number"));
        var error = assertThrows(ResponseStatusException.class, () -> PayrollCsv.identifier("+0012345", "account number"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }
}
