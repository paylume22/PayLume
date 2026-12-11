package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "companies")
public class CompanyEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "created_on", nullable = false)
    private LocalDate createdOn;
    @Column(name = "setup_completed", nullable = false)
    private Boolean setupCompleted;
    @Column(name = "country", nullable = true)
    private String country;
    @Column(name = "timezone", nullable = true)
    private String timezone;
    @Column(name = "industry", nullable = true)
    private String industry;
    @Column(name = "company_size", nullable = true)
    private String companySize;
    @Column(name = "business_address", nullable = true)
    private String businessAddress;
    @Column(name = "website", nullable = true)
    private String website;
    @Column(name = "logo_content_type", nullable = true)
    private String logoContentType;
    @Column(name = "logo_data", nullable = true)
    private String logoData;
    @Column(name = "terms_accepted_at", nullable = true)
    private OffsetDateTime termsAcceptedAt;
    @Column(name = "privacy_accepted_at", nullable = true)
    private OffsetDateTime privacyAcceptedAt;
    @Column(name = "terms_version", nullable = true)
    private String termsVersion;
    @Column(name = "privacy_version", nullable = true)
    private String privacyVersion;
    @Column(name = "owner_email_domain", nullable = true)
    private String ownerEmailDomain;
    @Column(name = "setup_step", nullable = false)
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
