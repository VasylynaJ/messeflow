package com.messeflow.messeflowapi.expense.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="expense_period_portions",uniqueConstraints=@UniqueConstraint(name="uk_expense_period_portion",columnNames={"distribution_id","period_start","period_end"}))
public class ExpensePeriodPortion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="distribution_id",nullable=false,updatable=false) private ExpensePeriodDistribution distribution;
    @Column(name="period_start",nullable=false,updatable=false) private LocalDate periodStart;
    @Column(name="period_end",nullable=false,updatable=false) private LocalDate periodEnd;
    @Column(name="actual_use_value",columnDefinition="numeric",updatable=false) private BigDecimal actualUseValue;
    @Column(name="allocated_amount",columnDefinition="numeric",updatable=false) private BigDecimal allocatedAmount;
    protected ExpensePeriodPortion() { }
    public ExpensePeriodPortion(LocalDate start,LocalDate end,BigDecimal use,BigDecimal amount){periodStart=start;periodEnd=end;actualUseValue=use;allocatedAmount=amount;}
    void attach(ExpensePeriodDistribution d){distribution=d;}
    public Long getId(){return id;} public ExpensePeriodDistribution getDistribution(){return distribution;}
    public LocalDate getPeriodStart(){return periodStart;} public LocalDate getPeriodEnd(){return periodEnd;}
    public BigDecimal getActualUseValue(){return actualUseValue;} public BigDecimal getAllocatedAmount(){return allocatedAmount;}
}
