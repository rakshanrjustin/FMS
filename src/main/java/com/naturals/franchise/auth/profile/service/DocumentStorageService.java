package com.naturals.franchise.auth.profile.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface DocumentStorageService {
    String store(MultipartFile file, String entityType, Long entityId) throws IOException;
}
