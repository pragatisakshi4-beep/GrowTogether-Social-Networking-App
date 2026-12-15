package com.growtogether.service;

import com.growtogether.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");
    private final Path rootUploadPath;

    public FileStorageService(@Value("${growtogether.upload.dir:uploads}") String uploadDir) {
        this.rootUploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new BadRequestException("Only image files (PNG, JPG, GIF, WEBP) are allowed.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "image.png";
        String ext = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Unsupported image extension. Use PNG, JPG, JPEG, GIF, or WEBP.");
        }

        String safeFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        String filename = UUID.randomUUID() + "." + ext;

        try {
            Path targetDir = rootUploadPath.resolve(safeFolder).normalize();
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw new BadRequestException("Invalid upload path.");
            }
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + safeFolder + "/" + filename;
        } catch (IOException ex) {
            throw new BadRequestException("Could not store uploaded image: " + ex.getMessage());
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "png";
        }
        return filename.substring(idx + 1).toLowerCase();
    }
}
