package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.response.DocumentResponse;
import com.naturals.franchise.auth.profile.entity.ProfileDocument;
import com.naturals.franchise.auth.profile.repository.ProfileDocumentRepository;
import com.naturals.franchise.auth.profile.service.DocumentService;
import com.naturals.franchise.auth.profile.service.DocumentStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentStorageService storageService;
    private final ProfileDocumentRepository documentRepo;

    public DocumentServiceImpl(DocumentStorageService storageService,
                               ProfileDocumentRepository documentRepo) {
        this.storageService = storageService;
        this.documentRepo = documentRepo;
    }

    @Override
    public DocumentResponse upload(String entityType, Long entityId, String documentType,
                                   MultipartFile file, Long uploadedBy) throws IOException {
        String fileUrl = storageService.store(file, entityType, entityId);

        ProfileDocument doc = new ProfileDocument();
        doc.setEntityType(entityType);
        doc.setEntityId(entityId);
        doc.setDocumentType(documentType);
        doc.setFileUrl(fileUrl);
        doc.setUploadedBy(uploadedBy);
        doc.setUploadedAt(LocalDateTime.now(ZoneOffset.UTC));
        doc = documentRepo.save(doc);

        return DocumentResponse.from(doc);
    }
}
