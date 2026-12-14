package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("onboarding_template_items")
public class OnboardingTemplateItemEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("template_id")
    private String templateId;
    @JdbcColumn("item_type")
    private String itemType;
    @JdbcColumn("title")
    private String title;
    @JdbcColumn("description")
    private String description;
    @JdbcColumn("due_after_days")
    private Integer dueAfterDays;
    @JdbcColumn("assignee_role")
    private String assigneeRole;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;

    public OnboardingTemplateItemEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }
    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getDueAfterDays() { return dueAfterDays; }
    public void setDueAfterDays(Integer dueAfterDays) { this.dueAfterDays = dueAfterDays; }
    public String getAssigneeRole() { return assigneeRole; }
    public void setAssigneeRole(String assigneeRole) { this.assigneeRole = assigneeRole; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
