package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.common.exception.BusinessValidationException;
import com.chubb.apac.claims.common.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class DocumentStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/jpg",
            "text/plain",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final Path rootLocation;

    public DocumentStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize document upload directory: " + rootLocation, ex);
        }
    }

    public StoredFile store(UUID claimId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Uploaded file must not be empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessValidationException("Unsupported file type. Allowed: PDF, PNG, JPEG, TXT, DOC, DOCX");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "document");
        String safeFileName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeFileName.contains("..")) {
            throw new BusinessValidationException("Invalid filename path sequence");
        }

        try {
            Path claimDir = rootLocation.resolve(claimId.toString()).normalize();
            if (!claimDir.startsWith(rootLocation)) {
                throw new BusinessValidationException("Invalid storage directory path");
            }
            Files.createDirectories(claimDir);

            String storedName = UUID.randomUUID() + "_" + safeFileName;
            Path targetPath = claimDir.resolve(storedName).normalize();
            if (!targetPath.startsWith(claimDir)) {
                throw new BusinessValidationException("Invalid file target path");
            }

            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored document {} for claim {} at {}", safeFileName, claimId, targetPath);

            return new StoredFile(safeFileName, contentType, file.getSize(), targetPath.toString());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store file " + safeFileName, ex);
        }
    }

    public Resource loadAsResource(String storagePath) {
        try {
            Path filePath = Paths.get(storagePath).toAbsolutePath().normalize();
            if (!filePath.startsWith(rootLocation)) {
                throw new BusinessValidationException("Unauthorized file path access");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("Document file could not be read");
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Document file could not be resolved");
        }
    }

    public record StoredFile(String fileName, String contentType, long fileSize, String storagePath) {
    }
}
