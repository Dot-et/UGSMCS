package et.edu.dbu.ugsmcs.shared.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-3.2.19 ? stores person photographs on disk.
 *
 * Stores under ./uploads/photos/{personId}.jpg
 * Returns the relative reference "photos/{personId}.jpg"
 */
@Service
public class FileStorageService {

    private static final Path BASE = Paths.get("uploads");

    public String storePersonPhoto(Long personId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only image files are allowed");
        }
        try {
            Path dir = BASE.resolve("photos");
            Files.createDirectories(dir);
            Path target = dir.resolve(personId + ".jpg");
            file.transferTo(target.toAbsolutePath().toFile());
            return "photos/" + personId + ".jpg";
        } catch (IOException e) {
            throw new RuntimeException("Failed to store photograph", e);
        }
    }

    public byte[] readPersonPhoto(String reference) {
        if (reference == null || reference.isBlank()) return null;
        try {
            Path p = BASE.resolve(reference).normalize();
            if (!p.startsWith(BASE) || !Files.exists(p)) return null;
            return Files.readAllBytes(p);
        } catch (IOException e) {
            return null;
        }
    }
}
