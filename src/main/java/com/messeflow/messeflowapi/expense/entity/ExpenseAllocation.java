package com.messeflow.messeflowapi.expense.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="expense_allocations", uniqueConstraints=@UniqueConstraint(name="uk_expense_allocation_revision", columnNames={"operating_expense_id", "revision_number"}))
public class ExpenseAllocation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="operating_expense_id", nullable=false, updatable=false) private OperatingExpense operatingExpense;
    @Column(name="revision_number", nullable=false, updatable=false) private int revisionNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30, updatable=false) private AllocationDriver driver;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private AllocationStatus status;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="confirmed_at") private Instant confirmedAt;
    @OneToMany(mappedBy="allocation", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<ExpenseAllocationPortion> portions=new ArrayList<>();
    protected ExpenseAllocation() { }
    public ExpenseAllocation(OperatingExpense expense, int revision, AllocationDriver driver, AllocationStatus status, Instant now) {
        this.operatingExpense=expense; this.revisionNumber=revision; this.driver=driver; this.status=status; this.createdAt=now;
    }
    public void addPortion(ExpenseAllocationPortion portion){ portions.add(portion); portion.attach(this); }
    public void confirm(){ status=AllocationStatus.CONFIRMED; confirmedAt=Instant.now(); }
    public void reject(){ status=AllocationStatus.REJECTED; }
    public Long getId(){return id;} public OperatingExpense getOperatingExpense(){return operatingExpense;}
    public int getRevisionNumber(){return revisionNumber;} public AllocationDriver getDriver(){return driver;}
    public AllocationStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public Instant getConfirmedAt(){return confirmedAt;} public List<ExpenseAllocationPortion> getPortions(){return List.copyOf(portions);}
}
