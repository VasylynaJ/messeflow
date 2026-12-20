package com.messeflow.messeflowapi.imports.entity;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="import_batch")
public class ImportBatch {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="exhibition_id") private Exhibition exhibition;
 @Column(length=100,nullable=false) private String exhibitionCode;
 @Column(columnDefinition="text",nullable=false) private String filename;
 @Column(columnDefinition="text") private String submittedBy;
 @Column(nullable=false) private Instant uploadedAt; private Instant confirmedAt;
 @Enumerated(EnumType.STRING) @Column(length=30,nullable=false) private ImportBatchStatus status;
 @Column(length=2000) private String failureDetails;
 @Column(columnDefinition="text") private String warningDetails;
 protected ImportBatch() {}
 public ImportBatch(String code,String filename,String user,Instant at){this.exhibitionCode=code;this.filename=filename;this.submittedBy=user;this.uploadedAt=at;this.status=ImportBatchStatus.PREVIEW_READY;}
 public Long getId(){return id;} public Exhibition getExhibition(){return exhibition;} public void setExhibition(Exhibition e){exhibition=e;}
 public String getExhibitionCode(){return exhibitionCode;} public String getFilename(){return filename;} public String getSubmittedBy(){return submittedBy;}
 public void setExhibitionCode(String code){this.exhibitionCode=code;}
 public String getWarningDetails(){return warningDetails;}
 public void addWarning(String warning){this.warningDetails=(this.warningDetails==null||this.warningDetails.isBlank()?"":this.warningDetails+"\n")+warning;}
 public Instant getUploadedAt(){return uploadedAt;} public Instant getConfirmedAt(){return confirmedAt;} public ImportBatchStatus getStatus(){return status;} public String getFailureDetails(){return failureDetails;}
 public void confirm(Instant at){status=ImportBatchStatus.CONFIRMED;confirmedAt=at;} public void cancel(){status=ImportBatchStatus.CANCELLED;} public void fail(String d){status=ImportBatchStatus.FAILED;failureDetails=d;}
}
