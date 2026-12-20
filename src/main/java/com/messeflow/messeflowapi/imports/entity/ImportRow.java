package com.messeflow.messeflowapi.imports.entity;
import jakarta.persistence.*;
@Entity @Table(name="import_row",indexes=@Index(name="ix_import_row_batch",columnList="batch_id"))
public class ImportRow {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="batch_id",nullable=false) private ImportBatch batch;
 @Enumerated(EnumType.STRING) @Column(length=30,nullable=false) private ImportRowType type;
 @Enumerated(EnumType.STRING) @Column(length=30,nullable=false) private ImportRowStatus status;
 @Column(nullable=false) private int sourceRowNumber;
 @Column(columnDefinition="text",nullable=false) private String payload;
 @Column(columnDefinition="text",nullable=false) private String errors;
 @Column(name="persisted_record_id") private Long persistedRecordId;
 protected ImportRow() {}
 public ImportRow(ImportBatch b,ImportRowType t,ImportRowStatus s,int n,String p,String e){batch=b;type=t;status=s;sourceRowNumber=n;payload=p;errors=e;}
 public Long getId(){return id;} public ImportBatch getBatch(){return batch;} public ImportRowType getType(){return type;} public ImportRowStatus getStatus(){return status;} public int getSourceRowNumber(){return sourceRowNumber;} public String getPayload(){return payload;} public String getErrors(){return errors;}
 public void update(ImportRowStatus s,String p,String e){status=s;payload=p;errors=e;}
 public Long getPersistedRecordId(){return persistedRecordId;} public void markImported(Long recordId){this.persistedRecordId=recordId;}
}
