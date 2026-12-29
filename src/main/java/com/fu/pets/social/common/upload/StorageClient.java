package com.fu.pets.social.common.upload;

/**
 * Persistence port for the shared upload component. The local-disk implementation can be swapped
 * for an object-storage implementation without touching callers.
 */
public interface StorageClient {

    /**
     * Persists the given bytes and returns the publicly accessible URL relative to the service
     * origin.
     *
     * @param content   the file bytes
     * @param extension the extension without a leading dot (e.g. {@code png})
     */
    String store(byte[] content, String extension);
}
