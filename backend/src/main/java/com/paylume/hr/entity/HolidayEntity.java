package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "holidays")
public class HolidayEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "holiday_on", nullable = false)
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
