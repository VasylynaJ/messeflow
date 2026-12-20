package com.messeflow.messeflowapi.expense.entity;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="expense_allocation_portions", uniqueConstraints=@UniqueConstraint(name="uk_expense_allocation_exhibition", columnNames={"allocation_id", "exhibition_id"}))
public class ExpenseAllocationPortion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="allocation_id", nullable=false, updatable=false) private ExpenseAllocation allocation;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="exhibition_id", nullable=false, updatable=false) private Exhibition exhibition;
    @Column(name="driver_value", columnDefinition="numeric") private BigDecimal driverValue;
    @Column(name="allocated_amount", columnDefinition="numeric") private BigDecimal allocatedAmount;
    protected ExpenseAllocationPortion() { }
    public ExpenseAllocationPortion(Exhibition exhibition, BigDecimal driverValue, BigDecimal allocatedAmount) {
        this.exhibition=exhibition; this.driverValue=driverValue; this.allocatedAmount=allocatedAmount;
    }
    void attach(ExpenseAllocation allocation){this.allocation=allocation;}
    public Long getId(){return id;} public ExpenseAllocation getAllocation(){return allocation;}
    public Exhibition getExhibition(){return exhibition;} public BigDecimal getDriverValue(){return driverValue;}
    public BigDecimal getAllocatedAmount(){return allocatedAmount;}
}
