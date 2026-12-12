package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "company_leave_settings")
public class CompanyLeaveSettingsEntity {
    @Id
    @Column(name = "id", nullable = false)
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "insufficient_balance_action", nullable = false)
    private String insufficientBalanceAction;

    public CompanyLeaveSettingsEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getInsufficientBalanceAction() { return insufficientBalanceAction; }
    public void setInsufficientBalanceAction(String insufficientBalanceAction) { this.insufficientBalanceAction = insufficientBalanceAction; }
}
