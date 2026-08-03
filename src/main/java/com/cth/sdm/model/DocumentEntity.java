package com.cth.sdm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
public class DocumentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "doc_id", nullable = false)
    private String docId; // P101, P201, etc.

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String phase;

    @Column(length = 1000)
    private String description;

    private String filename;
    private String filepath;

    @Column(name = "file_type")
    private String fileType; // EXCEL, WORD, PPTX, XML, OTHER

    @Column(name = "version_num")
    private String versionNum = "1.0";

    @Column(name = "doc_code")
    private String docCode;

    @Column(name = "app_code", length = 3, nullable = false)
    private String appCode;

    @Column(nullable = false)
    private String status; // PENDING_APPROVAL, APPROVED, REJECTED

    @Column(name = "maker_username", nullable = false)
    private String makerUsername;

    @Column(name = "checker_username")
    private String checkerUsername;

    @Column(name = "checker_comments", length = 1000)
    private String checkerComments;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt = LocalDateTime.now();

    @Column(name = "processed_status")
    private String processedStatus = "NOT_PROCESSED"; // PROCESSED, NOT_PROCESSED, PROCESSING_FAILED

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public String getFilepath() { return filepath; }
    public void setFilepath(String filepath) { this.filepath = filepath; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public String getVersionNum() { return versionNum; }
    public void setVersionNum(String versionNum) { this.versionNum = versionNum; }

    public String getDocCode() { return docCode; }
    public void setDocCode(String docCode) { this.docCode = docCode; }

    public String getAppCode() { return appCode; }
    public void setAppCode(String appCode) { this.appCode = appCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMakerUsername() { return makerUsername; }
    public void setMakerUsername(String makerUsername) { this.makerUsername = makerUsername; }

    public String getCheckerUsername() { return checkerUsername; }
    public void setCheckerUsername(String checkerUsername) { this.checkerUsername = checkerUsername; }

    public String getCheckerComments() { return checkerComments; }
    public void setCheckerComments(String checkerComments) { this.checkerComments = checkerComments; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public String getProcessedStatus() { return processedStatus; }
    public void setProcessedStatus(String processedStatus) { this.processedStatus = processedStatus; }
}
