package com.openhcms.document.service;

import java.io.IOException;

/**
 * Storage abstraction enabling local disk initially and S3-compatible object storage later.
 */
public interface DocumentStorageProvider {
    String providerName();
    String store(Long organizationId, String safeExtension, byte[] content) throws IOException;
    byte[] read(String storageKey) throws IOException;
}
