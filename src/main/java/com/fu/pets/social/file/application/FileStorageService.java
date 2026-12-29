package com.fu.pets.social.file.application;

import com.fu.pets.social.file.domain.InvalidFileException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Stores uploaded images on the local disk under a configurable directory. The image type is
 * detected from the real file content (magic bytes), not from the original filename or the
 * client-declared content type, so files that only rename their extension are rejected. Only
 * jpg/png/webp images up to 2MB are accepted; the stored name is a random UUID.
 */
@Service
public class FileStorageService {

    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private final Path uploadDir;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidFileException("图片大小不能超过 2MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("文件读取失败", e);
        }

        String extension = detectImageExtension(bytes);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Files.createDirectories(uploadDir);
            Files.write(uploadDir.resolve(filename), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("文件保存失败", e);
        }
        return new StoredFile("/uploads/" + filename);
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
        throw new InvalidFileException("仅支持 jpg/png/webp 图片");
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
