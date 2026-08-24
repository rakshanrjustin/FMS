package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.service.DocumentStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class LocalDocumentStorageServiceImpl implements DocumentStorageService {

    @Value("${app.storage.documents-path}")
    private String basePath;

    @Override
    public String store(MultipartFile file, String entityType, Long entityId) throws IOException {
        Path dir = Paths.get(basePath, entityType, entityId.toString());
        Files.createDirectories(dir);

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String ext = originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.'))
                : "";
        String filename = UUID.randomUUID() + ext;

        Path target = dir.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return entityType + "/" + entityId + "/" + filename;
    }
}
