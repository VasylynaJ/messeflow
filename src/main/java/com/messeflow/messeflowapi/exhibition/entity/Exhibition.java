
package com.messeflow.messeflowapi.exhibition.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "exhibitions")
public class Exhibition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 50, updatable = false)
    private String code;

    // Retained for existing rows; exhibition dates are not part of the MVP catalogue API.
    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(length = 150)
    private String venue;

    @Column(length = 100)
    private String city;

    // Retained for compatibility with existing rows; no exhibition lifecycle is defined in the MVP.
    @Column(length = 30)
    private String status;

    @Column(name = "demo_exhibition")
    private Boolean demoExhibition;

    /** Financial records linked to this exhibition inherit this synthetic-data classification. */
    @Column(name = "financial_data_synthetic")
    private Boolean financialDataSynthetic;

    public Exhibition() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getDemoExhibition() { return demoExhibition; }
    public void setDemoExhibition(Boolean demoExhibition) { this.demoExhibition = demoExhibition; }
    public Boolean getFinancialDataSynthetic() { return financialDataSynthetic; }
    public void setFinancialDataSynthetic(Boolean financialDataSynthetic) { this.financialDataSynthetic = financialDataSynthetic; }
}
