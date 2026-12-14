package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("companies")
public class CompanyEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("name")
    private String name;
    @JdbcColumn("created_on")
    private LocalDate createdOn;
    @JdbcColumn("setup_completed")
    private Boolean setupCompleted;
    @JdbcColumn("country")
    private String country;
    @JdbcColumn("timezone")
    private String timezone;
    @JdbcColumn("industry")
    private String industry;
    @JdbcColumn("company_size")
    private String companySize;
    @JdbcColumn("business_address")
    private String businessAddress;
    @JdbcColumn("website")
    private String website;
    @JdbcColumn("logo_content_type")
    private String logoContentType;
    @JdbcColumn("logo_data")
    private String logoData;
    @JdbcColumn("terms_accepted_at")
    private OffsetDateTime termsAcceptedAt;
    @JdbcColumn("privacy_accepted_at")
    private OffsetDateTime privacyAcceptedAt;
    @JdbcColumn("terms_version")
    private String termsVersion;
    @JdbcColumn("privacy_version")
    private String privacyVersion;
    @JdbcColumn("owner_email_domain")
    private String ownerEmailDomain;
    @JdbcColumn("setup_step")
    private Integer setupStep;

    public CompanyEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getCreatedOn() { return createdOn; }
    public void setCreatedOn(LocalDate createdOn) { this.createdOn = createdOn; }
    public Boolean getSetupCompleted() { return setupCompleted; }
    public void setSetupCompleted(Boolean setupCompleted) { this.setupCompleted = setupCompleted; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getCompanySize() { return companySize; }
    public void setCompanySize(String companySize) { this.companySize = companySize; }
    public String getBusinessAddress() { return businessAddress; }
    public void setBusinessAddress(String businessAddress) { this.businessAddress = businessAddress; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getLogoContentType() { return logoContentType; }
    public void setLogoContentType(String logoContentType) { this.logoContentType = logoContentType; }
    public String getLogoData() { return logoData; }
    public void setLogoData(String logoData) { this.logoData = logoData; }
    public OffsetDateTime getTermsAcceptedAt() { return termsAcceptedAt; }
    public void setTermsAcceptedAt(OffsetDateTime termsAcceptedAt) { this.termsAcceptedAt = termsAcceptedAt; }
    public OffsetDateTime getPrivacyAcceptedAt() { return privacyAcceptedAt; }
    public void setPrivacyAcceptedAt(OffsetDateTime privacyAcceptedAt) { this.privacyAcceptedAt = privacyAcceptedAt; }
    public String getTermsVersion() { return termsVersion; }
    public void setTermsVersion(String termsVersion) { this.termsVersion = termsVersion; }
    public String getPrivacyVersion() { return privacyVersion; }
    public void setPrivacyVersion(String privacyVersion) { this.privacyVersion = privacyVersion; }
    public String getOwnerEmailDomain() { return ownerEmailDomain; }
    public void setOwnerEmailDomain(String ownerEmailDomain) { this.ownerEmailDomain = ownerEmailDomain; }
    public Integer getSetupStep() { return setupStep; }
    public void setSetupStep(Integer setupStep) { this.setupStep = setupStep; }
}
