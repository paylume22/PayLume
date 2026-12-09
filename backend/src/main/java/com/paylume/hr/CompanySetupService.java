package com.paylume.hr;

import java.net.URI;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
class CompanySetupService {
    record Profile(String companyName, String country, String timezone, String industry, String companySize,
                   String businessAddress, String website, boolean hasLogo, boolean setupComplete, int setupStep) {}
    record ProfileUpdate(String companyName, String country, String timezone, String industry, String companySize,
                         String businessAddress, String website) {}
    record Logo(String contentType, String data) {}

    private static final long MAX_LOGO_BYTES = 5L * 1024 * 1024;
    private final JdbcClient jdbc;

    CompanySetupService(JdbcClient jdbc) { this.jdbc = jdbc; }

    Profile profile(HrService.Person actor) {
        requireOwner(actor);
        return jdbc.sql("""
                SELECT name AS company_name, country, timezone, industry, company_size,
                       business_address, website, (logo_data IS NOT NULL) AS has_logo,
                       setup_completed AS setup_complete, setup_step
                FROM companies WHERE id = :company
                """).param("company", actor.companyId()).query(Profile.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }

    @Transactional
    Profile updateProfile(HrService.Person actor, ProfileUpdate input) {
        requireOwner(actor);
        String companyName = input.companyName().strip();
        String country = input.country().strip();
        String timezone = input.timezone().strip();
        try {
            ZoneId.of(timezone);
        } catch (RuntimeException invalidZone) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid time zone, such as Asia/Kolkata.");
        }
        String size = clean(input.companySize());
        if (size != null && !java.util.Set.of("1-10", "11-50", "51-200", "201-500", "501-1000", "1000+").contains(size)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a listed company size.");
        }
        String website = clean(input.website());
        if (website != null) {
            try {
                URI uri = URI.create(website);
                if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                        || uri.getHost() == null || uri.getHost().isBlank()) throw new IllegalArgumentException();
            } catch (RuntimeException invalidWebsite) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a complete website address, including https://.");
            }
        }
        jdbc.sql("""
                UPDATE companies SET name = :name, country = :country, timezone = :timezone,
                    industry = :industry, company_size = :size, business_address = :address, website = :website
                WHERE id = :company
                """).param("name", companyName).param("country", country).param("timezone", timezone)
                .param("industry", clean(input.industry())).param("size", size)
                .param("address", clean(input.businessAddress())).param("website", website)
                .param("company", actor.companyId()).update();
        audit(actor, "COMPANY_PROFILE_UPDATED", companyName);
        return profile(actor);
    }

    @Transactional
    void updateLogo(HrService.Person actor, MultipartFile file) {
        requireOwner(actor);
        if (file == null || file.isEmpty() || file.getSize() > MAX_LOGO_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a logo file up to 5 MB.");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!java.util.Set.of("image/png", "image/jpeg", "image/webp").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a PNG, JPG, or WebP logo.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!matchesImageSignature(bytes, contentType) || !hasSafeImageDimensions(bytes, contentType)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid image with dimensions no larger than 8,192 × 8,192 pixels.");
            }
            jdbc.sql("UPDATE companies SET logo_content_type = :type, logo_data = :data WHERE id = :company")
                    .param("type", contentType).param("data", Base64.getEncoder().encodeToString(bytes))
                    .param("company", actor.companyId()).update();
            audit(actor, "COMPANY_LOGO_UPLOADED", "Company logo");
        } catch (java.io.IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The logo file could not be read.");
        }
    }

    Logo logo(HrService.Person actor) {
        if (actor.companyId() == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Company access is required.");
        return jdbc.sql("SELECT logo_content_type AS content_type, logo_data AS data FROM companies WHERE id = :company AND logo_data IS NOT NULL")
                .param("company", actor.companyId()).query(Logo.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No company logo has been uploaded."));
    }

    @Transactional
    void deleteLogo(HrService.Person actor) {
        requireOwner(actor);
        jdbc.sql("UPDATE companies SET logo_content_type = NULL, logo_data = NULL WHERE id = :company")
                .param("company", actor.companyId()).update();
        audit(actor, "COMPANY_LOGO_REMOVED", "Company logo");
    }

    @Transactional
    void complete(HrService.Person actor) {
        requireOwner(actor);
        Profile company = profile(actor);
        if (company.country() == null || company.timezone() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Save the company country and time zone before finishing setup.");
        }
        jdbc.sql("UPDATE companies SET setup_completed = TRUE, setup_step = 5 WHERE id = :company")
                .param("company", actor.companyId()).update();
    }

    @Transactional
    void saveProgress(HrService.Person actor, int step) {
        requireOwner(actor);
        if (step < 0 || step > 4) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid setup step.");
        jdbc.sql("UPDATE companies SET setup_step = :step WHERE id = :company AND setup_completed = FALSE")
                .param("step", step).param("company", actor.companyId()).update();
    }

    private void requireOwner(HrService.Person actor) {
        if (actor.companyId() == null || actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage company setup.");
        }
    }

    private void audit(HrService.Person actor, String action, String targetLabel) {
        jdbc.sql("""
                INSERT INTO company_audit_events (id, company_id, actor_id, action, target_id, target_label)
                VALUES (:id, :company, :actor, :action, :target, :label)
                """).param("id", java.util.UUID.randomUUID().toString()).param("company", actor.companyId())
                .param("actor", actor.id()).param("action", action).param("target", actor.companyId())
                .param("label", targetLabel).update();
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.strip(); }

    private boolean matchesImageSignature(byte[] bytes, String contentType) {
        if ("image/png".equals(contentType)) {
            byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
            return bytes.length >= signature.length && java.util.Arrays.equals(signature, java.util.Arrays.copyOf(bytes, signature.length));
        }
        if ("image/jpeg".equals(contentType)) return bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff;
        return bytes.length >= 12 && new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                && new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
    }

    private boolean hasSafeImageDimensions(byte[] bytes, String contentType) throws java.io.IOException {
        int width;
        int height;
        if ("image/png".equals(contentType)) {
            if (bytes.length < 24 || !new String(bytes, 12, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("IHDR")) return false;
            width = readBigEndianInt(bytes, 16);
            height = readBigEndianInt(bytes, 20);
        } else if ("image/jpeg".equals(contentType)) {
            try (javax.imageio.stream.ImageInputStream stream = javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
                if (stream == null) return false;
                java.util.Iterator<javax.imageio.ImageReader> readers = javax.imageio.ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) return false;
                javax.imageio.ImageReader reader = readers.next();
                try {
                    reader.setInput(stream, true, true);
                    width = reader.getWidth(0);
                    height = reader.getHeight(0);
                } finally {
                    reader.dispose();
                }
            }
        } else {
            if (bytes.length < 25) return false;
            String chunk = new String(bytes, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if ("VP8X".equals(chunk) && bytes.length >= 30) {
                width = 1 + readLittleEndian24(bytes, 24);
                height = 1 + readLittleEndian24(bytes, 27);
            } else if ("VP8L".equals(chunk) && bytes.length >= 25 && (bytes[20] & 0xff) == 0x2f) {
                int b1 = bytes[21] & 0xff, b2 = bytes[22] & 0xff, b3 = bytes[23] & 0xff, b4 = bytes[24] & 0xff;
                width = 1 + (((b2 & 0x3f) << 8) | b1);
                height = 1 + (((b4 & 0x0f) << 10) | (b3 << 2) | ((b2 & 0xc0) >> 6));
            } else if ("VP8 ".equals(chunk) && bytes.length >= 30
                    && (bytes[23] & 0xff) == 0x9d && (bytes[24] & 0xff) == 0x01 && (bytes[25] & 0xff) == 0x2a) {
                width = ((bytes[27] & 0x3f) << 8) | (bytes[26] & 0xff);
                height = ((bytes[29] & 0x3f) << 8) | (bytes[28] & 0xff);
            } else return false;
        }
        return width > 0 && height > 0 && width <= 8192 && height <= 8192 && (long) width * height <= 20_000_000L;
    }

    private int readBigEndianInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xff) << 24) | ((bytes[offset + 1] & 0xff) << 16)
                | ((bytes[offset + 2] & 0xff) << 8) | (bytes[offset + 3] & 0xff);
    }

    private int readLittleEndian24(byte[] bytes, int offset) {
        return (bytes[offset] & 0xff) | ((bytes[offset + 1] & 0xff) << 8) | ((bytes[offset + 2] & 0xff) << 16);
    }
}
