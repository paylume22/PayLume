package com.paylume.hr.entity;
import com.paylume.hr.persistence.JdbcColumn;
import com.paylume.hr.persistence.JdbcId;
import com.paylume.hr.persistence.JdbcTable;
import com.paylume.hr.persistence.JdbcVersion;

import java.time.LocalDate;
@JdbcTable("holidays")
public class HolidayEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("name")
    private String name;
    @JdbcColumn("holiday_on")
    private LocalDate holidayOn;

    public HolidayEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getHolidayOn() { return holidayOn; }
    public void setHolidayOn(LocalDate holidayOn) { this.holidayOn = holidayOn; }
}
