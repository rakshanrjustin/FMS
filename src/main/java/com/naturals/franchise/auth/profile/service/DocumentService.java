package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.response.DocumentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface DocumentService {
    DocumentResponse upload(String entityType, Long entityId, String documentType, MultipartFile file, Long uploadedBy) throws IOException;
}
