package com.naturals.franchise.auth.profile.controller;

import com.naturals.franchise.auth.profile.dto.response.DocumentResponse;
import com.naturals.franchise.auth.profile.service.DocumentService;
import com.naturals.franchise.auth.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam String entityType,
            @RequestParam Long entityId,
            @RequestParam String documentType,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails userDetails) throws IOException {
        DocumentResponse response = documentService.upload(
                entityType, entityId, documentType, file, userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
