package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;
@JdbcTable("company_leave_settings")
public class CompanyLeaveSettingsEntity {
    @JdbcId
    @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("insufficient_balance_action")
    private String insufficientBalanceAction;

    public CompanyLeaveSettingsEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getInsufficientBalanceAction() { return insufficientBalanceAction; }
    public void setInsufficientBalanceAction(String insufficientBalanceAction) { this.insufficientBalanceAction = insufficientBalanceAction; }
}
