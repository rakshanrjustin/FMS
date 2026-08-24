package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.ProfileDocument;

import java.time.LocalDateTime;

public class DocumentResponse {

    private Long id;
    private String entityType;
    private Long entityId;
    private String documentType;
    private String fileUrl;
    private Long uploadedBy;
    private LocalDateTime uploadedAt;
    private boolean verified;

    public static DocumentResponse from(ProfileDocument d) {
        DocumentResponse r = new DocumentResponse();
        r.id = d.getId();
        r.entityType = d.getEntityType();
        r.entityId = d.getEntityId();
        r.documentType = d.getDocumentType();
        r.fileUrl = d.getFileUrl();
        r.uploadedBy = d.getUploadedBy();
        r.uploadedAt = d.getUploadedAt();
        r.verified = d.isVerified();
        return r;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public Long getEntityId() { return entityId; }
    public void setEntityId(Long entityId) { this.entityId = entityId; }

    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public Long getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(Long uploadedBy) { this.uploadedBy = uploadedBy; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
}
