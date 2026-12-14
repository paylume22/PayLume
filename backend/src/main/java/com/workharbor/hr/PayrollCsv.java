package com.workharbor.hr;

import java.text.Normalizer;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PayrollCsv {
    private PayrollCsv() {}

    static String text(String value) {
        // A visible prefix stays harmless if a spreadsheet saves the field back to CSV.
        return quote(hasFormulaPrefix(value) ? "Text: " + value : value);
    }

    static String identifier(String value, String field) {
        // Payment and filing identifiers must reach the recipient verbatim.
        if (hasFormulaPrefix(value)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Correct the " + field + " in employee payroll details before downloading the CSV.");
        }
        return quote(value);
    }

    static boolean hasFormulaPrefix(String value) {
        if (value == null || value.isEmpty()) return false;
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC);
        for (int index = 0; index < normalized.length();) {
            int character = normalized.codePointAt(index);
            if (character == '=' || character == '+' || character == '-' || character == '@'
                    || character == '\t' || character == '\r' || character == '\n') return true;
            if (!Character.isWhitespace(character) && !Character.isSpaceChar(character)
                    && Character.getType(character) != Character.FORMAT && !Character.isISOControl(character)
                    && character != '\'') return false;
            index += Character.charCount(character);
        }
        return false;
    }

    private static String quote(String value) {
        return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\"";
    }
}
