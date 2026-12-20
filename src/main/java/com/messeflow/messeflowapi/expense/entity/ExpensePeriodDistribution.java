package com.messeflow.messeflowapi.expense.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="expense_period_distributions", uniqueConstraints=@UniqueConstraint(name="uk_expense_period_revision",columnNames={"operating_expense_id","revision_number"}))
public class ExpensePeriodDistribution {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="operating_expense_id",nullable=false,updatable=false) private OperatingExpense expense;
    @Column(name="revision_number",nullable=false,updatable=false) private int revisionNumber;
    @Column(name="calculation_basis",nullable=false,columnDefinition="text",updatable=false) private String calculationBasis;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private AllocationStatus status;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="confirmed_at") private Instant confirmedAt;
    @OneToMany(mappedBy="distribution",cascade=CascadeType.ALL,orphanRemoval=true) private List<ExpensePeriodPortion> portions=new ArrayList<>();
    protected ExpensePeriodDistribution() { }
    public ExpensePeriodDistribution(OperatingExpense expense,int revision,String basis,AllocationStatus status,Instant createdAt){this.expense=expense;this.revisionNumber=revision;this.calculationBasis=basis;this.status=status;this.createdAt=createdAt;}
    public void addPortion(ExpensePeriodPortion p){portions.add(p);p.attach(this);}
    public void confirm(){status=AllocationStatus.CONFIRMED;confirmedAt=Instant.now();}
    public void reject(){status=AllocationStatus.REJECTED;}
    public Long getId(){return id;} public OperatingExpense getExpense(){return expense;} public int getRevisionNumber(){return revisionNumber;}
    public String getCalculationBasis(){return calculationBasis;} public AllocationStatus getStatus(){return status;}
    public Instant getCreatedAt(){return createdAt;} public Instant getConfirmedAt(){return confirmedAt;} public List<ExpensePeriodPortion> getPortions(){return List.copyOf(portions);}
}
