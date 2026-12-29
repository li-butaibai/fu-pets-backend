package com.fu.pets.social.common.upload;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * REST entry for the shared social image upload. Requires a valid access token (default security
 * rule); success is wrapped into the unified envelope by {@code ApiResponseAdvice}.
 */
@RestController
@RequestMapping("/api/social/files")
public class ImageUploadController {

    private final ImageUploadService imageUploadService;

    public ImageUploadController(ImageUploadService imageUploadService) {
        this.imageUploadService = imageUploadService;
    }

    @PostMapping
    public StoredImage upload(@RequestParam("file") MultipartFile file) {
        return imageUploadService.store(readBytes(file));
    }

    private byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return new byte[0];
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("文件读取失败", e);
        }
    }
}
