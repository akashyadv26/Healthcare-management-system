package com.openhcms.document.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
public class LocalDocumentStorageProvider implements DocumentStorageProvider {

    private final Path rootDir;

    public LocalDocumentStorageProvider(@Value("${openhcms.storage.local-dir:./storage/documents}") String dir) {
        this.rootDir = Path.of(dir).toAbsolutePath().normalize();
    }

    @Override
    public String providerName() {
        return "LOCAL";
    }

    @Override
    public String store(Long organizationId, String safeExtension, byte[] content) throws IOException {
        Path orgDir = rootDir.resolve(String.valueOf(organizationId)).normalize();
        if (!orgDir.startsWith(rootDir)) {
            throw new SecurityException("Invalid storage path");
        }
        Files.createDirectories(orgDir);
        String filename = UUID.randomUUID() + safeExtension;
        Path target = orgDir.resolve(filename).normalize();
        if (!target.startsWith(orgDir)) {
            throw new SecurityException("Invalid storage target");
        }
        Files.write(target, content);
        return organizationId + "/" + filename;
    }

    @Override
    public byte[] read(String storageKey) throws IOException {
        Path target = rootDir.resolve(storageKey).normalize();
        if (!target.startsWith(rootDir)) {
            throw new SecurityException("Path traversal blocked");
        }
        return Files.readAllBytes(target);
    }
}
