package com.chubb.apac.claims.claim.dto;

import com.chubb.apac.claims.claim.entity.ClaimDocument;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimDocumentDto {
    private UUID id;
    private String fileName;
    private String contentType;
    private long fileSize;
    private String description;
    private String uploadedByName;
    private UUID uploadedById;
    private Instant uploadedAt;

    public static ClaimDocumentDto from(ClaimDocument doc) {
        return ClaimDocumentDto.builder()
                .id(doc.getId())
                .fileName(doc.getFileName())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .description(doc.getDescription())
                .uploadedByName(doc.getUploadedBy().getFullName())
                .uploadedById(doc.getUploadedBy().getId())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }
}
