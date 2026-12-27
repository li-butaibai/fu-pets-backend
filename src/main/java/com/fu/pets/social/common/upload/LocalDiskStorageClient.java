package com.fu.pets.social.common.upload;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Local-disk storage for the MVP. Writes files under {@code {uploadDir}/{yyyyMM}/{uuid}.{ext}} and
 * returns the {@code /uploads/{yyyyMM}/{uuid}.{ext}} URL served by {@code WebConfig}.
 */
@Component
public class LocalDiskStorageClient implements StorageClient {

    private static final DateTimeFormatter MONTH_DIR = DateTimeFormatter.ofPattern("yyyyMM");

    private final Path uploadDir;

    public LocalDiskStorageClient(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(byte[] content, String extension) {
        String month = YearMonth.now().format(MONTH_DIR);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Path dir = uploadDir.resolve(month);
            Files.createDirectories(dir);
            Files.write(dir.resolve(filename), content);
        } catch (IOException e) {
            throw new IllegalStateException("文件保存失败", e);
        }
        return "/uploads/" + month + "/" + filename;
    }
}
