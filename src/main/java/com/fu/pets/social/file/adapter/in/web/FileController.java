package com.fu.pets.social.file.adapter.in.web;

import com.fu.pets.social.file.application.FileStorageService;
import com.fu.pets.social.file.application.StoredFile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST adapter for image upload. Public endpoint: registration uploads the avatar before the
 * account exists, so no authentication is required here.
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping
    public StoredFile upload(@RequestParam("file") MultipartFile file) {
        return fileStorageService.store(file);
    }
}
