package com.fu.pets.social.common.upload;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import org.springframework.stereotype.Service;

/**
 * Shared image upload: validates size (≤2MB) and real content type (jpg/png/webp via magic bytes),
 * then delegates persistence to a {@link StorageClient}. Non-image content maps to 20002 and
 * oversized content to 20003, per the technical-design error table.
 */
@Service
public class ImageUploadService {

    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private final StorageClient storageClient;

    public ImageUploadService(StorageClient storageClient) {
        this.storageClient = storageClient;
    }

    public StoredImage store(byte[] content) {
        if (content == null || content.length == 0) {
            throw new SocialException(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE);
        }
        if (content.length > MAX_SIZE_BYTES) {
            throw new SocialException(SocialErrorCode.IMAGE_TOO_LARGE);
        }
        String extension = detectImageExtension(content);
        String url = storageClient.store(content, extension);
        return new StoredImage(url);
    }

    private String detectImageExtension(byte[] bytes) {
        if (startsWith(bytes, PNG_SIGNATURE)) {
            return "png";
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
            return "jpg";
        }
        if (bytes.length >= 12
                && (bytes[0] & 0xFF) == 'R' && (bytes[1] & 0xFF) == 'I'
                && (bytes[2] & 0xFF) == 'F' && (bytes[3] & 0xFF) == 'F'
                && (bytes[8] & 0xFF) == 'W' && (bytes[9] & 0xFF) == 'E'
                && (bytes[10] & 0xFF) == 'B' && (bytes[11] & 0xFF) == 'P') {
            return "webp";
        }
        throw new SocialException(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE);
    }

    private boolean startsWith(byte[] bytes, byte[] prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (bytes[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
